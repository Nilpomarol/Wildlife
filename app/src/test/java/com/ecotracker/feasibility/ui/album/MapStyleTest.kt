package com.wildlife.feasibility.ui.album

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.ui.theme.albumColors
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapStyleTest {
    private val look = albumColors(null, dark = false)
    private val colors = look.map
    private val barcelona = GeoPoint(2.15f, 41.35f)

    private fun JSONObject.layers() = getJSONArray("layers").let { all -> List(all.length()) { all.getJSONObject(it) } }

    @Test
    fun `the style is whole, and every layer has where to read from`() {
        val marks = MapMarks(
            own = mapOf(barcelona to "L’\"Ametlla\""), zones = listOf(barcelona), common = listOf(CommonArea(barcelona, 2)),
        )
        for (style in listOf(mapStyle(colors, marks, english = false), mapStyle(colors, marks.copy(stars = true), english = true))) {
            val read = JSONObject(style)
            val sources = read.getJSONObject("sources").keys().asSequence().toSet()
            val layers = read.layers()
            assertEquals(layers.size, layers.map { it.getString("id") }.toSet().size)
            assertTrue(layers.filter { it.has("source") }.all { it.getString("source") in sources })
            assertTrue("own" in layers.map { it.getString("id") })
        }
        assertFalse("own" in JSONObject(mapStyle(colors, MapMarks(), english = false)).layers().map { it.getString("id") })
    }

    @Test
    fun `the regions say their species, and a frame only when a list is complete`() {
        val regions = listOf(
            RegionOnMap("a", "Europa \"A\"", 120, hasAlbum = true, allIcons = true, allEssentials = true),
            RegionOnMap("b", "B", 0, hasAlbum = true), RegionOnMap("c", "C", 3, hasAlbum = false),
        )
        val layers = JSONObject(regionsStyle(look, regions)).layers().associateBy { it.getString("id") }

        assertTrue(""""a",120""" in layers.getValue(REGIONS).toString())
        assertTrue("""["b"]""" in layers.getValue("to-find").getJSONArray("filter").toString())
        fun framed(id: String) = layers.getValue(id).getJSONArray("filter").getJSONArray(2).getJSONArray(1).toString()
        assertEquals(listOf("""["a"]""", "[]"), listOf("frame-icons", "frame-essentials").map(::framed))
        // Before anything is known, and with nothing found.
        JSONObject(regionsStyle(look, emptyList()))
        JSONObject(regionsStyle(look, regions.map { it.copy(found = 0, allIcons = false, allEssentials = false) }))
    }

    @Test
    fun `a map has all its places inside, and one alone is not too close`() {
        val places = listOf(barcelona, GeoPoint(-6.4f, 37f), GeoPoint(3.2f, 42.3f))
        val window = MapWindow.around(places, 380f, 200f)
        val projection = Projection(window, Size(760f, 400f), 2f)

        assertTrue(places.map(projection::offset).all { it.x in 20f..740f && it.y in 20f..380f })
        assertEquals(MapWindow.PLACE, MapWindow.around(listOf(barcelona), 380f, 200f).zoom)
        val middle = Projection(MapWindow(barcelona, 5f), Size(100f, 100f), 1f).offset(barcelona)
        assertEquals(0f, (middle - Offset(50f, 50f)).getDistance(), 0.1f)
        // Over the date line, the short way.
        val fiji = Projection(MapWindow(GeoPoint(179.5f, 0f), 3f), Size(400f, 400f), 1f)
        assertTrue(fiji.offset(GeoPoint(-179.5f, 0f)).x in 200f..240f)
    }

    @Test
    fun `a map never shows beyond the world, so that photos stay on their place`() {
        fun edges(window: MapWindow, height: Float) = Projection(window, Size(400f, height), 1f).run {
            offset(GeoPoint(0f, 85.05f)).y to offset(GeoPoint(0f, -85.05f)).y
        }
        // Higher than the whole world, near a pole, and one that already fits.
        val (top, bottom) = edges(MapWindow(barcelona, -0.5f).insideWorld(900f), 900f)
        assertEquals(0f, top, 1f)
        assertEquals(900f, bottom, 1f)
        assertEquals(0f, edges(MapWindow(GeoPoint(0f, 80f), 1f).insideWorld(900f), 900f).first, 1f)
        assertEquals(MapWindow(barcelona, 5f), MapWindow(barcelona, 5f).insideWorld(900f))
    }

    @Test
    fun `the credit has its corner, on top of every name`() {
        val window = MapWindow(barcelona, 5f)
        val corner = window.corner(380f, 200f)
        val drawn = Projection(window, Size(760f, 400f), 2f).offset(corner)
        assertEquals(0f, (drawn - Offset(0f, 400f)).getDistance(), 0.5f)
        val style = JSONObject(mapStyle(colors, MapMarks(), english = false, credit = corner))
        assertEquals(CREDIT, style.layers().last().getString("id"))
        assertEquals(1, style.getJSONObject("sources").getJSONObject(CREDIT).getJSONObject("data").getJSONArray("features").length())
    }

    @Test
    fun `photos that would cover each other are one group, and names never cover anything`() {
        fun photo(longitude: Float, latitude: Float, place: String? = "Lloc") = MapPhoto(GeoPoint(longitude, latitude), null, "birds", 1, false, place)
        val photos = listOf(photo(2.15f, 41.35f), photo(2.25f, 41.35f), photo(3.15f, 41.35f), photo(-6.4f, 37f, null))

        val far = grouped(photos, 5f)
        assertEquals(listOf(3, 1), far.map { it.size })
        assertEquals(listOf(far.first()), named(far, 5f).toList())
        val close = grouped(photos, 9.5f)
        assertEquals(4, close.size)
        // The two that are side by side have room for only one name.
        assertEquals(2, named(close, 9.5f).size)
    }
}
