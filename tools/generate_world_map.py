"""Prepare the world map that the app carries, from OpenStreetMap data (OpenFreeMap) and terrain tiles.

Everything the app does not draw is left out, so that the whole world down to zoom 6 fits in the app. See
"Maps" in docs/ui_architecture.md. Needs Pillow. The downloads stay in build/map-source, so that it can be
stopped and run again. OpenFreeMap allows offline downloads of up to 3,000 tiles with at most four at a time:
run each part on its own, and then `pack`.

    python tools/generate_world_map.py low | west | east | shade | glyphs | pack
"""

from __future__ import annotations

import gzip
import io
import json
import math
import struct
import sys
import time
import unicodedata
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "build/map-source"
ASSETS = ROOT / "app/src/main/assets/map"
FONTS = ROOT / "app/src/main/res/font"
AGENT = {"User-Agent": "offline-map-pack/1.0", "Accept-Encoding": "gzip"}
PLANET = "https://tiles.openfreemap.org/planet"
TERRAIN = "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png"

#: The closest zoom in the app. A closer look needs the tiles that the phone saves.
WORLD_ZOOM = 6

# --- What the app draws ------------------------------------------------------------------------------------

KEPT = {
    "place": ("class", "rank"), "park": ("class", "rank"), "water": ("class",), "waterway": ("class",),
    "water_name": ("class",), "mountain_peak": ("ele", "rank"), "landcover": ("class",), "landuse": ("class",),
    "boundary": ("admin_level", "maritime"), "transportation": ("class",),
}
NAMED = {"place", "park", "waterway", "water_name", "mountain_peak"}
CLASSES = {
    "place": {"country", "city", "town", "village"}, "landuse": {"residential"},
    "transportation": {"motorway", "trunk"}, "waterway": {"river", "canal"},
    "landcover": {"wood", "grass", "sand", "rock", "ice", "wetland"},
}
NAMES = ("name:latin", "name:ca", "name:en")


def varint(data: bytes, at: int) -> tuple[int, int]:
    result = shift = 0
    while True:
        byte = data[at]
        at += 1
        result |= (byte & 127) << shift
        shift += 7
        if byte < 128:
            return result, at


def to_varint(number: int) -> bytes:
    out = bytearray()
    while number > 127:
        out.append(number & 127 | 128)
        number >>= 7
    out.append(number)
    return bytes(out)


def fields(data: bytes):
    at = 0
    while at < len(data):
        key, at = varint(data, at)
        kind = key & 7
        if kind == 0:
            value, at = varint(data, at)
        else:
            size, at = varint(data, at) if kind == 2 else ({1: 8, 5: 4}[kind], at)
            value = data[at:at + size]
            at += size
        yield key >> 3, kind, value


def block(field: int, value: bytes) -> bytes:
    return to_varint(field << 3 | 2) + to_varint(len(value)) + value


def number(field: int, value: int) -> bytes:
    return to_varint(field << 3) + to_varint(value)


def plain(value: bytes):
    for field, kind, content in fields(value):
        if field == 1:
            return content.decode()
        if field == 6:
            return (content >> 1) ^ -(content & 1)
        return content if kind == 0 else None
    return None


#: A tile is 4,096 units and 512dp wide. Smaller lakes and parks than this are left out, and so are points
#: that move a line less than half a dp.
SMALLEST = 20
EXACT = 3


def lighter(shape: bytes, kind: int) -> bytes:
    """The same lines or polygons (kind 2 and 3) without what is too small to see."""
    numbers, at = [], 0
    while at < len(shape):
        value, at = varint(shape, at)
        numbers.append(value)
    parts, x, y, at = [], 0, 0, 0
    while at < len(numbers):
        command, count = numbers[at] & 7, numbers[at] >> 3
        at += 1
        if command == 7:
            continue
        for _ in range(count):
            x += (numbers[at] >> 1) ^ -(numbers[at] & 1)
            y += (numbers[at + 1] >> 1) ^ -(numbers[at + 1] & 1)
            at += 2
            if command == 1:
                parts.append([])
            parts[-1].append((x, y))
    out, x, y = [], 0, 0
    dropped = False
    for part in parts:
        if kind == 3:
            wide = max(p[0] for p in part) - min(p[0] for p in part)
            high = max(p[1] for p in part) - min(p[1] for p in part)
            hole = sum(a[0] * b[1] - b[0] * a[1] for a, b in zip(part, part[1:] + part[:1])) < 0
            kept = part
            if len(part) > 4:
                half = len(part) // 2
                kept = straight(part[:half + 1])[:-1] + straight(part[half:] + part[:1])[:-1]
            small = max(wide, high) < SMALLEST or len(kept) < 3
            # A hole goes with the polygon around it.
            if small or hole and dropped:
                dropped = dropped if hole else True
                continue
            if not hole:
                dropped = False
        else:
            kept = straight(part)
        moves = []
        for point in kept:
            for step in (point[0] - x, point[1] - y):
                moves.append(step << 1 if step >= 0 else (-step << 1) - 1)
            x, y = point
        out += [1 << 3 | 1, *moves[:2], (len(kept) - 1) << 3 | 2, *moves[2:]]
        if kind == 3:
            out.append(1 << 3 | 7)
    return b"".join(map(to_varint, out))


def straight(points: list) -> list:
    """Without the points that hardly move the line (Douglas and Peucker)."""
    keep = {0, len(points) - 1}
    todo = [(0, len(points) - 1)]
    while todo:
        first, last = todo.pop()
        (ax, ay), (bx, by) = points[first], points[last]
        length = math.hypot(bx - ax, by - ay)
        far, where = EXACT, None
        for i in range(first + 1, last):
            px, py = points[i]
            away = abs((bx - ax) * (ay - py) - (ax - px) * (by - ay)) / length if length else math.hypot(px - ax, py - ay)
            if away > far:
                far, where = away, i
        if where is not None:
            keep.add(where)
            todo += [(first, where), (where, last)]
    return [points[i] for i in sorted(keep)]


def trimmed(tile: bytes) -> bytes:
    """A vector tile with only the layers, things and names that the app draws."""
    out = b""
    for _, _, layer in fields(tile):
        name, keys, values, features, rest = "", [], [], [], b""
        for field, _, value in fields(layer):
            if field == 1:
                name = value.decode()
            elif field == 2:
                features.append(value)
            elif field == 3:
                keys.append(value.decode())
            elif field == 4:
                values.append(value)
            else:
                rest += number(field, value)
        if name not in KEPT:
            continue
        new_keys: dict[str, int] = {}
        new_values: dict[bytes, int] = {}
        body = b""
        for feature in features:
            tags, shape, lines, kind = [], b"", b"", 1
            for field, _, value in fields(feature):
                if field == 2:
                    at = 0
                    while at < len(value):
                        tag, at = varint(value, at)
                        tags.append(tag)
                elif field == 3:
                    kind = value
                elif field == 4:
                    lines = value
            has = {keys[key]: values[value] for key, value in zip(tags[::2], tags[1::2])}
            is_ = {key: plain(has[key]) for key in ("class", "admin_level", "rank") if key in has}
            if name in CLASSES and is_.get("class") not in CLASSES[name]:
                continue
            if name == "boundary" and is_.get("admin_level") not in (2, 4):
                continue
            if kind > 1:
                lines = lighter(lines, kind)
            if not lines:
                continue
            shape = number(3, kind) + block(4, lines)
            kept = {key: has[key] for key in KEPT[name] if key in has}
            if name in NAMED:
                known = has.get("name:latin") or has.get("name")
                kept.update({key: has[key] for key in NAMES if key in has and (key == "name:latin" or has[key] != known)})
                if "name:latin" not in kept and "name" in has:
                    kept["name"] = has["name"]
            packed = b"".join(
                to_varint(new_keys.setdefault(key, len(new_keys))) + to_varint(new_values.setdefault(value, len(new_values)))
                for key, value in kept.items()
            )
            body += block(2, block(2, packed) + shape)
        if body:
            out += block(3, block(1, name.encode()) + body + b"".join(block(3, key.encode()) for key in new_keys)
                         + b"".join(block(4, value) for value in new_values) + rest)
    return out


# --- Shading ------------------------------------------------------------------------------------------------

def shade(heights: list[list[float]], metres: float):
    """Light from the north-west as a transparent picture. MapTiles.kt draws the same for closer tiles."""
    from PIL import Image

    size = len(heights)
    picture = Image.new("LA", (size, size))
    pixels = picture.load()
    for y in range(size):
        for x in range(size):
            if heights[y][x] <= 0:
                continue
            # Twice the step at the edges, where there is nothing on one side.
            left, right = max(x - 1, 0), min(x + 1, size - 1)
            above, below = max(y - 1, 0), min(y + 1, size - 1)
            slope = ((heights[y][right] - heights[y][left]) / (right - left)
                     + (heights[below][x] - heights[above][x]) / (below - above)) / metres
            steep = math.tanh(slope * 4)
            pixels[x, y] = (0 if steep < 0 else 255, int(abs(steep) * 150) // 6 * 6)
    return picture


# --- Downloads ----------------------------------------------------------------------------------------------

def fetch(url: str, file: Path) -> bytes:
    if not file.exists():
        for wait in (1, 4, 10, None):
            try:
                with urllib.request.urlopen(urllib.request.Request(url, headers=AGENT), timeout=30) as answer:
                    data = answer.read()
                    if answer.headers.get("Content-Encoding") == "gzip":
                        data = gzip.decompress(data)
                break
            except urllib.error.HTTPError as error:
                if error.code in (204, 404):
                    data = b""
                    break
                if wait is None:
                    raise
                time.sleep(wait)
            except OSError:
                if wait is None:
                    raise
                time.sleep(wait)
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_bytes(data)
    return file.read_bytes()


def vector(zoom: int, columns: range) -> None:
    info = json.loads(fetch(PLANET, SOURCE / "planet.json"))["tiles"][0]
    tiles = [(zoom, x, y) for x in columns for y in range(2 ** zoom)]
    with ThreadPoolExecutor(4) as pool:
        list(pool.map(lambda t: fetch(info.format(z=t[0], x=t[1], y=t[2]), SOURCE / "vector/{}/{}/{}".format(*t)), tiles))


def shading(zoom: int = WORLD_ZOOM) -> None:
    from concurrent.futures import ProcessPoolExecutor

    # Only where the map has something besides the sea.
    tiles = [(zoom, x, y) for x in range(2 ** zoom) for y in range(2 ** zoom) if has_land(SOURCE / f"vector/{zoom}/{x}/{y}")]
    print(len(tiles), "tiles with land")
    with ProcessPoolExecutor(4) as pool:
        list(pool.map(shade_tile, tiles, chunksize=8))


def has_land(file: Path) -> bool:
    layers = {plain(layer) for _, _, layer in fields(file.read_bytes() if file.exists() else b"")}
    return bool(layers & {"landcover", "place", "park", "boundary", "transportation", "waterway", "landuse", "mountain_peak"})


def shade_tile(tile: tuple[int, int, int]) -> None:
    from PIL import Image

    z, x, y = tile
    out = SOURCE / f"shade/{z}/{x}/{y}"
    if out.exists():
        return
    picture = Image.open(io.BytesIO(fetch(TERRAIN.format(z=z, x=x, y=y), SOURCE / f"terrain/{z}/{x}/{y}.png"))).convert("RGB")
    points = list(picture.getdata())
    size = picture.width
    heights = [[r * 256 + g + b / 256 - 32768 for r, g, b in points[row * size:(row + 1) * size]] for row in range(size)]
    latitude = math.atan(math.sinh(math.pi * (1 - 2 * (y + 0.5) / 2 ** z)))
    shaded = shade(heights, 40_075_016 * math.cos(latitude) / 2 ** z / size)
    data = io.BytesIO()
    if shaded.getextrema()[1][1] > 0:
        shaded.save(data, "WEBP", quality=20, alpha_quality=25, method=6)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_bytes(data.getvalue())


# --- Letters ------------------------------------------------------------------------------------------------

def glyphs(font: str, name: str) -> None:
    """The letters as distances to their edge, the format of MapLibre: 24px high with 3px around them."""
    from PIL import Image, ImageDraw, ImageFont

    big, around, reach = 6, 3, 8
    face = ImageFont.truetype(str(FONTS / f"{font}.ttf"), 24 * big)
    above, _ = face.getmetrics()
    missing = face.getmask("\uffff").getbbox(), face.getlength("\uffff")
    lacks = lambda letter: letter != " " and (face.getmask(letter).getbbox(), face.getlength(letter)) == missing
    for start in range(0, 0x2300, 256):
        body = b""
        for code in range(start, start + 256):
            letter = chr(code)
            if lacks(letter):
                # Such as those of Vietnam: better without its accents than a hole in the name.
                letter = unicodedata.normalize("NFD", letter)[0]
                if code < 32 or lacks(letter):
                    continue
            box = face.getbbox(letter)
            left, top = math.floor(box[0] / big), math.floor(box[1] / big)
            width, height = math.ceil(box[2] / big) - left, math.ceil(box[3] / big) - top
            entry = number(1, code)
            if width > 0 and height > 0 and letter.strip():
                sheet = Image.new("L", ((width + 2 * around) * big, (height + 2 * around) * big))
                ImageDraw.Draw(sheet).text(((around - left) * big, (around - top) * big), letter, 255, face)
                entry += block(2, distances(sheet, big, reach))
            else:
                width = height = top = left = 0
            zigzag = lambda n: n << 1 if n >= 0 else (-n << 1) - 1
            entry += number(3, width) + number(4, height) + number(5, zigzag(left))
            # MapLibre expects the line of the letters 26px below their top.
            entry += number(6, zigzag(round(above / big) - top - 26)) + number(7, round(face.getlength(letter) / big))
            body += block(3, entry)
        # The app answers with nothing for a range that has no file.
        if not body:
            continue
        folder = ASSETS / "glyphs" / name
        folder.mkdir(parents=True, exist_ok=True)
        (folder / f"{start}-{start + 255}.pbf").write_bytes(
            block(1, block(1, name.encode()) + block(2, f"{start}-{start + 255}".encode()) + body))


def distances(sheet, big: int, reach: int) -> bytes:
    pixels = sheet.load()
    inside = [[pixels[x, y] > 127 for x in range(sheet.width)] for y in range(sheet.height)]
    to_out, to_in = far(inside, True), far(inside, False)
    out = bytearray()
    for y in range(big // 2, sheet.height, big):
        for x in range(big // 2, sheet.width, big):
            distance = (math.sqrt(to_in[y][x]) - math.sqrt(to_out[y][x])) / big
            out.append(max(0, min(255, round(255 - 255 * (distance / reach + 0.25)))))
    return bytes(out)


def far(inside: list[list[bool]], from_inside: bool) -> list[list[float]]:
    """The square of the distance to the nearest pixel of the other kind (Felzenszwalb and Huttenlocher)."""
    endless = 1e12

    def line(values):
        n, peaks, edges, k = len(values), [0], [-endless, endless], 0
        for q in range(1, n):
            while True:
                p = peaks[k]
                cross = ((values[q] + q * q) - (values[p] + p * p)) / (2 * q - 2 * p)
                if cross > edges[k] or k == 0:
                    break
                k -= 1
            if cross <= edges[k]:
                k = -1
                cross = -endless
            k += 1
            del peaks[k:], edges[k:]
            peaks.append(q)
            edges.extend((cross, endless))
        out, k = [], 0
        for q in range(n):
            while edges[k + 1] < q:
                k += 1
            out.append((q - peaks[k]) ** 2 + values[peaks[k]])
        return out

    grid = [[endless / 1e3 if cell == from_inside else 0.0 for cell in row] for row in inside]
    columns = [line(list(column)) for column in zip(*grid)]
    return [line(list(row)) for row in zip(*columns)]


# --- The files of the app -----------------------------------------------------------------------------------

def prepared(tile: bytes) -> bytes:
    small = trimmed(tile) if tile else b""
    return gzip.compress(small, 9, mtime=0) if small else b""


def pack(kind: str, prepare) -> None:
    """Where each tile begins, as big-endian integers, and then the tiles. Tile z/x/y is number (4^z-1)/3 + y*2^z + x."""
    from multiprocessing import Pool

    files = [SOURCE / f"{kind}/{z}/{x}/{y}" for z in range(WORLD_ZOOM + 1) for y in range(2 ** z) for x in range(2 ** z)]
    begins, body = [], bytearray()
    with Pool(6) as pool:
        for tile in pool.imap(prepare, (file.read_bytes() if file.exists() else b"" for file in files), chunksize=32):
            begins.append(len(body))
            body += tile
    begins.append(len(body))
    first = 4 * len(begins)
    ASSETS.mkdir(parents=True, exist_ok=True)
    (ASSETS / f"{kind}.tiles").write_bytes(struct.pack(f">{len(begins)}I", *(first + at for at in begins)) + body)
    print(kind, round((first + len(body)) / 1e6, 1), "MB")


def main(part: str) -> None:
    if part == "low":
        for zoom in range(WORLD_ZOOM):
            vector(zoom, range(2 ** zoom))
    elif part in ("west", "east"):
        half = 2 ** WORLD_ZOOM // 2
        vector(WORLD_ZOOM, range(half) if part == "west" else range(half, 2 * half))
    elif part == "shade":
        for zoom in range(3, WORLD_ZOOM + 1):
            shading(zoom)
    elif part == "glyphs":
        from multiprocessing import Pool
        with Pool(3) as pool:
            pool.starmap(glyphs, [("sofia_sans_semibold", "Regular"), ("sofia_sans_bold", "Bold"), ("sofia_sans_italic", "Italic")])
    elif part == "pack":
        pack("vector", prepared)
        pack("shade", bytes)
    else:
        raise SystemExit(__doc__)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "")
