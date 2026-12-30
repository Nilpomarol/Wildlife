package com.wildlife.feasibility.ui.album

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.MapTiles
import com.wildlife.feasibility.ui.theme.AlbumColors
import com.wildlife.feasibility.ui.theme.AlbumFixedColors
import com.wildlife.feasibility.ui.theme.MapColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.json.JSONObject

/** What a map has over the land. */
@Immutable
data class MapMarks(
    /** The middle of areas of about 10 km with something of the user, never exact places, and their names. */
    val own: Map<GeoPoint, String?> = emptyMap(),
    /** The areas of the user as a star, for a map that also has [common]. */
    val stars: Boolean = false,
    /** The wide areas that iNaturalist publishes for a protected animal. */
    val zones: List<GeoPoint> = emptyList(),
    /** Where other people see a species: the more, the darker. */
    val common: List<CommonArea> = emptyList(),
    /** Where the app puts photos over the map, so that no name is written under them. */
    val photos: List<GeoPoint> = emptyList(),
)

/** How a region stands on the map of the regions. */
@Immutable
data class RegionOnMap(
    val key: String,
    val name: String,
    val found: Int,
    /** False for a region that nobody has made a catalogue for yet. */
    val hasAlbum: Boolean,
    val allIcons: Boolean = false,
    val allEssentials: Boolean = false,
)

/**
 * The base of every map, in the style language of MapLibre, with the [marks] on it.
 *
 * @param closest the closest squares to ask for. A small map uses only the ones of the app.
 * @param credit the place under the corner with the credit, where no name is written.
 */
internal fun mapStyle(
    colors: MapColors, marks: MapMarks, english: Boolean, closest: Int = MapTiles.CLOSEST_ZOOM, credit: GeoPoint? = null,
): String {
    val name = if (english) """["coalesce",["get","name:en"],["get","name:latin"],["get","name:ca"]]"""
    else """["coalesce",["get","name:ca"],["get","name:latin"],["get","name:en"]]"""

    fun layer(id: String, from: String, type: String, paint: String, filter: String? = null, more: String = "") =
        """{"id":"$id","type":"$type","source":"map","source-layer":"$from","paint":{$paint}${filter?.let { ""","filter":$it""" }.orEmpty()}$more}"""

    fun land(kind: String, color: Color) =
        layer("land-$kind", "landcover", "fill", """"fill-color":"${color.css}"""", """["==",["get","class"],"$kind"]""")

    fun text(
        id: String, from: String, font: String, size: Double, color: Color, least: Double, filter: String? = null, layout: String = "",
    ) = layer(
        id, from, "symbol", """"text-color":"${color.css}","text-halo-color":"${colors.halo.css}","text-halo-width":1.6""", filter,
        ""","minzoom":$least,"layout":{"text-field":$name,"text-font":["$font"],"text-size":$size,"text-max-width":7$layout}""",
    )

    fun town(kind: String, font: String, size: Double, color: Color, least: Double) = text(
        kind, "place", font, size, color, least, """["==",["get","class"],"$kind"]""",
        ""","symbol-sort-key":["coalesce",["get","rank"],99],"text-padding":6""",
    )

    fun border(level: Int, paint: String, least: Int) = layer(
        "border-$level", "boundary", "line", """"line-color":"${colors.border.css}",$paint""",
        """["all",["==",["get","admin_level"],$level],["!=",["get","maritime"],1]]""", ""","minzoom":$least""",
    )

    val layers = listOf(
        """{"id":"land","type":"background","paint":{"background-color":"${colors.land.css}"}}""",
        land("wood", colors.forest), land("grass", colors.grass), land("sand", colors.sand),
        land("rock", colors.rock), land("ice", colors.rock), land("wetland", colors.wetland),
        layer("town-land", "landuse", "fill", """"fill-color":"${colors.town.css}""""),
        layer("park", "park", "fill", """"fill-color":"${colors.park.css}","fill-opacity":0.18"""),
        """{"id":"shade","type":"raster","source":"shade","paint":{"raster-fade-duration":0,"raster-opacity":0.55}}""",
        layer("park-edge", "park", "line", """"line-color":"${colors.park.css}","line-opacity":0.55,"line-width":1"""),
        layer("water", "water", "fill", """"fill-color":["match",["get","class"],"ocean","${colors.sea.css}","${colors.water.css}"]"""),
        layer("river", "waterway", "line", """"line-color":"${colors.water.css}","line-width":["interpolate",["linear"],["zoom"],6,0.8,10,2]"""),
        layer(
            "road", "transportation", "line", """"line-color":"${colors.road.css}","line-width":["interpolate",["linear"],["zoom"],7,0.7,10,1.8]""",
            """["in",["get","class"],["literal",["motorway","trunk"]]]""", ""","minzoom":7""",
        ),
        border(4, """"line-width":0.5,"line-dasharray":[4,3],"line-opacity":0.7""", 5),
        border(2, """"line-width":["interpolate",["linear"],["zoom"],0,0.3,5,0.7,9,1]""", 0),
        *marks.layersUnderNames(colors).toTypedArray(),
        text("river-name", "waterway", "Italic", 12.0, colors.waterText, 7.5, """["==",["get","class"],"river"]""", ""","symbol-placement":"line","symbol-spacing":350"""),
        layer(
            "peak", "mountain_peak", "symbol", """"text-color":"${colors.inkSoft.css}","text-halo-color":"${colors.halo.css}","text-halo-width":1.6""",
            """["<=",["get","rank"],2]""",
            ""","minzoom":7.5,"layout":{"icon-image":"$PEAK","text-field":["concat",$name,"\n",["to-string",["get","ele"]]," m"],"text-font":["Regular"],"text-size":11.5,"text-anchor":"top","text-offset":[0,0.4],"text-padding":12,"symbol-sort-key":["-",0,["coalesce",["get","ele"],0]]}""",
        ),
        text("park-name", "park", "Italic", 12.5, colors.parkText, 6.8, layout = ""","symbol-sort-key":["coalesce",["get","rank"],99],"text-padding":10"""),
        town("village", "Regular", 12.0, colors.inkSoft, 8.6), town("town", "Regular", 13.0, colors.inkSoft, 6.0),
        text("water-name", "water_name", "Italic", 12.5, colors.waterText, 1.0, """["!=",["geometry-type"],"LineString"]"""),
        town("city", "Bold", 14.5, colors.ink, 3.8), town("country", "Bold", 14.0, colors.inkSoft, 1.5),
        *marks.layersOverNames(colors).toTypedArray(),
        """{"id":"photos","type":"symbol","source":"photos","layout":{"icon-image":"$ROOM","icon-allow-overlap":true}}""",
    )
    val sources = """"map":{"type":"vector","tiles":["${MapTiles.ADDRESS}/vector/{z}/{x}/{y}"],"maxzoom":$closest},""" +
        """"shade":{"type":"raster","tiles":["${MapTiles.ADDRESS}/shade/{z}/{x}/{y}"],"tileSize":256,"maxzoom":$closest},""" +
        """"own":${features(marks.own.map { (at, place) -> Feature(at, place) })},""" +
        """"squares":${squares(marks.own.keys)},""" +
        """"zones":${features(marks.zones.map { Feature(it) })},""" +
        """"photos":${features(marks.photos.map { Feature(it) })},""" +
        """"common":${features(marks.common.map { Feature(it.middle, step = it.step) })}"""
    return style(sources, layers, credit)
}

private fun steps(values: List<Any>) =
    """["step",["get","step"],${values.first()},${values.drop(1).withIndex().joinToString(",") { (i, value) -> "${i + 1},$value" }}]"""

private fun MapMarks.layersUnderNames(colors: MapColors) = listOfNotNull(
    if (common.isEmpty()) null
    // About the size of what is counted together, and never too small to see.
    else """{"id":"common","type":"circle","source":"common","layout":{"circle-sort-key":["get","step"]},"paint":{"circle-radius":["interpolate",["exponential",2],["zoom"],3,${steps(listOf(3.0, 3.4, 3.9, 4.4, 4.9))},7,${steps(listOf(48, 54, 62, 70, 78))}],"circle-color":${steps(colors.seen.map { """"${it.css}"""" })},"circle-opacity":["interpolate",["linear"],["zoom"],4,0.95,7,0.6]}}""",
    if (zones.isEmpty()) null
    // iNaturalist moves a protected place inside a square of 0.2 degrees.
    else """{"id":"zones","type":"circle","source":"zones","paint":{"circle-radius":["interpolate",["exponential",2],["zoom"],5.6,14,9.5,206],"circle-color":"${colors.own.css}","circle-opacity":0.25,"circle-stroke-color":"${colors.own.css}","circle-stroke-width":2}}""",
    if (stars) null
    else """{"id":"square","type":"fill","source":"squares","minzoom":7,"paint":{"fill-color":"${colors.own.css}","fill-opacity":0.35}}""",
    if (stars) null
    else """{"id":"square-edge","type":"line","source":"squares","minzoom":7,"paint":{"line-color":"${colors.own.css}","line-width":2}}""",
)

private fun MapMarks.layersOverNames(colors: MapColors): List<String> {
    fun name(offset: String) = """"text-field":["coalesce",["get","name"],""],"text-font":["Bold"],"text-size":15,"text-anchor":"left","text-offset":$offset,"text-max-width":20"""
    val paint = """"paint":{"text-color":"${colors.ink.css}","text-halo-color":"${colors.halo.css}","text-halo-width":2}"""
    val far = """{"id":"own","type":"symbol","source":"own"${if (stars) "" else ""","maxzoom":7"""},"layout":{"icon-image":"${if (stars) OWN_STAR else OWN_SQUARE}","icon-allow-overlap":true,"text-optional":true,${name("[0.9,0]")}},$paint}"""
    // From close, the name goes beside the square, which grows with the map.
    val close = """{"id":"own-name","type":"symbol","source":"own","minzoom":7,"layout":{${name("""["interpolate",["exponential",2],["zoom"],7,["literal",[1,0]],9.5,["literal",[3.8,0]]]""")}},$paint}"""
    return if (own.isEmpty()) emptyList() else if (stars) listOf(far) else listOf(far, close)
}

/**
 * The regions by the species found in them. The ones whose Icons or Essentials are all found have
 * the frame of their cards as an edge, and as on a card the one of the Icons goes first. Their names appear from closer, where they fit.
 */
internal fun regionsStyle(look: AlbumColors, regions: List<RegionOnMap>): String {
    val colors = look.map
    fun match(otherwise: String, value: (RegionOnMap) -> String?) = regions.mapNotNull { region -> value(region)?.let { """"${region.key}",$it""" } }
        .joinToString(",").let { cases -> if (cases.isEmpty()) otherwise else """["match",["get","region"],$cases,$otherwise]""" }
    fun filter(which: (RegionOnMap) -> Boolean) =
        """["in",["get","region"],["literal",[${regions.filter(which).joinToString(",") { """"${it.key}"""" }}]]]"""
    fun frame(id: String, color: Color, width: Double, which: (RegionOnMap) -> Boolean) =
        """{"id":"$id","type":"line","source":"regions","filter":${filter(which)},"layout":{"line-join":"round"},"paint":{"line-color":"${color.css}","line-width":["interpolate",["linear"],["zoom"],0,${width * 0.4},4,$width]}}"""
    val fill = """["step",${match("0") { it.found.takeIf { found -> found > 0 }?.toString() }},"${colors.land.css}",${FOUND_STEPS.zip(colors.found).joinToString(",") { (from, color) -> """$from,"${color.css}"""" }}]"""
    val layers = listOf(
        """{"id":"sea","type":"background","paint":{"background-color":"${colors.sea.css}"}}""",
        """{"id":"$REGIONS","type":"fill","source":"regions","paint":{"fill-color":$fill}}""",
        """{"id":"edges","type":"line","source":"regions","paint":{"line-color":["case",${filter { it.found > 0 }},"${colors.halo.css}","${colors.border.css}"],"line-width":0.8}}""",
        """{"id":"to-find","type":"line","source":"regions","filter":${filter { it.hasAlbum && it.found == 0 }},"paint":{"line-color":"${colors.ink.css}","line-width":1.4,"line-dasharray":[2,1.5]}}""",
        frame("frame-room", colors.halo, 4.2) { it.allIcons || it.allEssentials },
        frame("frame-icons", look.iconFrame, 2.8) { it.allIcons },
        frame("frame-essentials", look.essentialFrame, 2.8) { it.allEssentials && !it.allIcons },
        """{"id":"$SELECTED","type":"line","source":"regions","filter":["==",["get","region"],""],"paint":{"line-color":"${colors.ink.css}","line-width":2.5}}""",
        """{"id":"names","type":"symbol","source":"labels","minzoom":1.4,"layout":{"text-field":${match("\"\"") { JSONObject.quote(it.name) }},"text-font":["Bold"],"text-size":14,"text-max-width":8,"text-padding":4,"symbol-sort-key":["-",0,${match("0") { "${it.found}" }}]},"paint":{"text-color":"${colors.ink.css}","text-halo-color":"${colors.halo.css}","text-halo-width":1.8}}""",
    )
    return style(
        """"regions":{"type":"geojson","data":"${MapTiles.ADDRESS}/atlas/regional-atlas-v1.geojson"},""" +
            """"labels":{"type":"geojson","data":"${MapTiles.ADDRESS}/atlas/regional-atlas-labels-v1.geojson"}""",
        layers, credit = null,
    )
}

/** The species from which a region takes each colour of `MapColors.found`. */
internal val FOUND_STEPS = listOf(1, 25, 100, 250)

internal const val REGIONS = "regions"
internal const val SELECTED = "selected"
private const val PEAK = "peak"
internal const val OWN_STAR = "own-star"
private const val OWN_SQUARE = "own-square"
private const val ROOM = "room"
internal const val CREDIT = "credit"

/** What is last here is first to get its room. */
private fun style(sources: String, layers: List<String>, credit: GeoPoint?): String {
    val room = """{"id":"$CREDIT","type":"symbol","source":"$CREDIT","layout":{"icon-image":"$CREDIT","icon-anchor":"bottom-left","icon-allow-overlap":true}}"""
    return     """{"version":8,"glyphs":"${MapTiles.ADDRESS}/glyphs/{fontstack}/{range}.pbf","sources":{$sources,"$CREDIT":${features(listOfNotNull(credit).map { Feature(it) })}},"layers":[${(layers + room).joinToString(",")}]}"""
}

private class Feature(val at: GeoPoint, val name: String? = null, val step: Int? = null)

private fun features(all: List<Feature>) = collection(
    all.map {
        val properties = listOfNotNull(it.name?.let { name -> """"name":${JSONObject.quote(name)}""" }, it.step?.let { step -> """"step":$step""" })
        """{"type":"Feature","properties":{${properties.joinToString(",")}},"geometry":{"type":"Point","coordinates":[${it.at.longitude},${it.at.latitude}]}}"""
    },
)

/** The areas of about 10 km as they are, not only their middle. */
private fun squares(middles: Set<GeoPoint>) = collection(
    middles.map { (x, y) ->
        val corners = listOf(-1 to -1, 1 to -1, 1 to 1, -1 to 1, -1 to -1).joinToString(",") { (i, j) -> "[${x + i * HALF_AREA},${y + j * HALF_AREA}]" }
        """{"type":"Feature","properties":{},"geometry":{"type":"Polygon","coordinates":[[$corners]]}}"""
    },
)

private fun collection(features: List<String>) =
    """{"type":"geojson","data":{"type":"FeatureCollection","features":[${features.joinToString(",")}]}}"""

private const val HALF_AREA = 0.05f

private val Color.css: String get() = String.format(Locale.ROOT, "#%06X", toArgb() and 0xFFFFFF)

/** The drawings that the styles ask for by name, at the size of this screen. */
internal fun mapImages(colors: AlbumColors, density: Float): Map<String, Bitmap> {
    val map = colors.map
    return mapOf(
        PEAK to drawn(9f, density) { fill(polygon(0f to -3.5f, 4f to 3f, -4f to 3f), map.inkSoft) },
        // A photo and the name under it.
        ROOM to drawn(90f, density) {},
        CREDIT to drawn(124f, density, 26f) {},
        OWN_STAR to drawn(26f, density) {
            circle(12.5f, map.ownEdge)
            circle(10f, AlbumFixedColors.MarkInk)
            fill(star(6.5f), AlbumFixedColors.MarkStar)
        },
        OWN_SQUARE to drawn(20f, density) {
            square(9.5f, 4f, map.ownEdge)
            square(7f, 2.5f, map.own)
        },
    )
}

/** Draws in dp, with 0 in the middle. */
private class Drawing(private val canvas: Canvas) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun circle(radius: Float, color: Color) = canvas.drawCircle(0f, 0f, radius, paint.apply { this.color = color.toArgb() })
    fun square(half: Float, corner: Float, color: Color) =
        canvas.drawRoundRect(-half, -half, half, half, corner, corner, paint.apply { this.color = color.toArgb() })
    fun fill(path: Path, color: Color) = canvas.drawPath(path, paint.apply { this.color = color.toArgb() })
}

private fun drawn(size: Float, density: Float, height: Float = size, draw: Drawing.() -> Unit): Bitmap {
    val pixels = (size * density).toInt()
    val bitmap = Bitmap.createBitmap(pixels, (height * density).toInt(), Bitmap.Config.ARGB_8888)
    bitmap.density = (density * 160).toInt()
    val canvas = Canvas(bitmap)
    canvas.translate(pixels / 2f, bitmap.height / 2f)
    canvas.scale(density, density)
    Drawing(canvas).draw()
    return bitmap
}

private fun polygon(vararg points: Pair<Float, Float>) = Path().apply {
    points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
    close()
}

private fun star(radius: Float) = polygon(
    *Array(10) {
        val angle = -PI / 2 + it * PI / 5
        val far = if (it % 2 == 0) radius else radius * 0.45f
        (far * cos(angle)).toFloat() to (far * sin(angle)).toFloat()
    },
)
