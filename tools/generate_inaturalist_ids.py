"""Generate the iNaturalist ID lookups that connect observations to the bundled guides.

Run when the region list or guide species change (needs a connection, read-only):

    python tools/generate_inaturalist_ids.py

Writes app/src/main/assets/catalogues/inaturalist-ids.json with:
  place_regions  iNaturalist country place ID -> region key
  renamed_taxa   any other ID of a guide species -> the ID its guide uses. Either the guide moved
                 to the current ID (taxon_changes.yaml), or it still uses the retired one.
"""

import json
import sqlite3
import time
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/main/assets/catalogues"
ASSIGNMENTS = ROOT / "catalogues/country_territory_assignments.yaml"
CHANGES = ROOT / "catalogues/taxon_changes.yaml"

# Countries that iNaturalist does not list as countries.
EXTRA_PLACES = {6848: "PR", 7316: "GU", 7887: "Taiwan", 8355: "MP", 8548: "AS", 10319: "VI"}

# Countries that the approved assignments split into parts, all within one region.
PLACE_TO_MAP_UNIT = {
    "Akrotiri and Dhekelia": "Akrotiri",
    "Antigua and Barbuda": "Antigua",
    "Belgium": "Brussels",
    "Bosnia and Herzegovina": "Fed. of Bos. & Herz.",
    "Bouvet Island": "Bouvet I.",
    "Clipperton Island": "Clipperton I.",
    "French Southern Territories": "Fr. S. Antarctic Lands",
    "Heard Island and McDonald Islands": "Heard I. and McDonald Is.",
    "Northern Cyprus": "N. Cyprus",
    "Palestine": "West Bank",
    "Reunion": "Réunion",
    "South Georgia and the South Sandwich Islands": "S. Geo. and the Is.",
    "United Kingdom": "England",
    "United States Minor Outlying Islands": "Midway Is.",
}


def fetch(url: str, **parameters):
    request = urllib.request.Request(
        f"{url}?{urllib.parse.urlencode(parameters)}",
        headers={"User-Agent": "wildlife-catalogue-tools/1.0"},
    )
    with urllib.request.urlopen(request, timeout=40) as response:
        result = json.load(response)
    time.sleep(1.1)
    return result


def country_places() -> dict[int, tuple[str, str | None]]:
    places = {}
    page = 1
    while batch := fetch(
        "https://www.inaturalist.org/places.json", place_type="country", per_page=200, page=page
    ):
        places.update({p["id"]: (p["name"], p.get("code")) for p in batch if p["admin_level"] == 0})
        page += 1
    places.update({place_id: (code, code) for place_id, code in EXTRA_PLACES.items()})
    return places


def place_regions() -> dict[int, str]:
    source = json.loads(ASSIGNMENTS.read_text(encoding="utf-8"))
    by_code = {a["territory"]: a["region"] for a in source["assignments"]}
    by_unit = {u["map_unit"]: u.get("region") for u in source["map_unit_assignments"]}
    regions, unresolved = {}, []
    for place_id, (name, code) in country_places().items():
        unit = PLACE_TO_MAP_UNIT.get(name, name)
        if code not in by_code and unit not in by_unit:
            unresolved.append((place_id, name, code))
        elif region := by_code.get(code) or by_unit[unit]:  # None means deliberately unsupported
            regions[place_id] = region
    if unresolved:
        raise SystemExit(f"No approved region for: {unresolved}")
    if missing := set(by_code.values()) - set(regions.values()):
        raise SystemExit(f"Regions without any country: {sorted(missing)}")
    return regions


def renamed_taxa() -> dict[int, int]:
    uri = f"{(ASSETS / 'catalogue.sqlite').as_uri()}?mode=ro&immutable=1"
    with sqlite3.connect(uri, uri=True) as database:
        guide_ids = [r[0] for r in database.execute(
            "SELECT DISTINCT taxon_id FROM regional_taxon ORDER BY taxon_id")]
    # Sightings saved on a phone before the change can still have the previous ID.
    changes = json.loads(CHANGES.read_text(encoding="utf-8"))["changes"]
    renamed = {row["previous_taxon_id"]: row["accepted_taxon_id"] for row in changes}
    for start in range(0, len(guide_ids), 200):
        retired = fetch(
            "https://api.inaturalist.org/v2/taxa",
            id=",".join(map(str, guide_ids[start:start + 200])),
            is_active="false", per_page=200, fields="(id:!t,current_synonymous_taxon_ids:!t)",
        )["results"]
        for taxon in retired:
            for current in taxon.get("current_synonymous_taxon_ids") or []:
                if current not in guide_ids:
                    renamed[current] = taxon["id"]
    return renamed


def main() -> None:
    lookups = {"place_regions": place_regions(), "renamed_taxa": renamed_taxa()}
    text = json.dumps(
        {name: {str(k): v for k, v in sorted(ids.items())} for name, ids in lookups.items()},
        indent=1,
    )
    (ASSETS / "inaturalist-ids.json").write_text(text + "\n", encoding="utf-8", newline="\n")
    print({name: len(ids) for name, ids in lookups.items()})


if __name__ == "__main__":
    main()
