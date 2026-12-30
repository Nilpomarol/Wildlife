package com.wildlife.feasibility

import android.content.Context
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.ui.album.GeoPoint
import java.io.File
import java.util.zip.GZIPOutputStream
import okhttp3.Request
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapTilesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val tiles = MapTiles(context)

    @Test
    fun `the app carries the whole world, with its names and its mountains`() {
        val spain = String(tiles.read(MapTile(TileKind.VECTOR, 6, 32, 23)), Charsets.ISO_8859_1)

        assertTrue("Barcelona" in spain)
        assertTrue("water" in spain)
        assertEquals("RIFF", String(tiles.read(MapTile(TileKind.SHADE, 6, 32, 23)), 0, 4))
        assertTrue(tiles.read(MapTile(TileKind.VECTOR, 0, 0, 0)).isNotEmpty())
        assertTrue("the last one", tiles.read(MapTile(TileKind.SHADE, 6, 63, 63)).size < 1_000_000)
    }

    @Test
    fun `the map library gets the world, the letters and the regions from the phone`() {
        fun get(path: String) = tiles.client.newCall(Request.Builder().url("${MapTiles.ADDRESS}/$path").build()).execute().use { it.code to it.body!!.bytes().size }

        assertEquals(200, get("vector/6/32/23").first)
        assertTrue(get("glyphs/Bold/0-255.pbf").second > 10_000)
        assertEquals("letters it does not have", 204 to 0, get("glyphs/Bold/65024-65279.pbf"))
        assertTrue(get("atlas/regional-atlas-labels-v1.geojson").second > 1_000)
    }

    @Test
    fun `what was saved is read without internet, until it is forgotten`() {
        val tile = MapTile(TileKind.VECTOR, 9, 259, 191)
        val file = File(context.noBackupFilesDir, "map/vector/9/259/191").apply { parentFile!!.mkdirs() }
        GZIPOutputStream(file.outputStream()).use { it.write(byteArrayOf(1, 2, 3)) }

        assertTrue(tiles.isSaved(tile))
        assertArrayEquals(byteArrayOf(1, 2, 3), tiles.read(tile))
        assertTrue(tiles.clear())
        assertFalse(tiles.isSaved(tile))
    }

    @Test
    fun `a place needs few squares, and places close to each other share them`() {
        val barcelona = MapTiles.around(2.15, 41.35)
        val zooms = barcelona.groupBy(MapTile::zoom)

        assertEquals(setOf(7, 8, 9), zooms.keys)
        assertTrue(MapTile(TileKind.VECTOR, 9, 259, 191) in barcelona)
        assertTrue("${barcelona.size}", barcelona.size in 12..60)
        val areas = listOf(GeoPoint(2.15f, 41.35f), GeoPoint(2.25f, 41.45f))
        val missing = MapSaver.missing(areas) { it.zoom == 7 }
        assertEquals(missing.distinct(), missing)
        assertTrue(missing.none { it.zoom == 7 })
        assertTrue(missing.size < 2 * barcelona.size)
        // Around the date line, and near a pole.
        assertTrue(MapTiles.around(179.95, -17.0).all { it.x in 0 until (1 shl it.zoom) && it.y in 0 until (1 shl it.zoom) })
        assertTrue(MapTiles.around(15.0, 84.9).all { it.y in 0 until (1 shl it.zoom) })
    }

    @Test
    fun `slopes to the north-west are light, the others dark, and the sea has nothing`() {
        val size = 4
        assertNull(shade(FloatArray(16) { -10f }, size, 100.0))
        val down = shade(FloatArray(16) { 1_000f - 100 * (it % size + it / size) }, size, 100.0)!!
        val up = shade(FloatArray(16) { 100f + 100 * (it % size + it / size) }, size, 100.0)!!

        assertEquals(0, Color.red(down[5]))
        assertEquals(255, Color.red(up[5]))
        assertTrue(Color.alpha(up[5]) > 50)
        assertEquals(Color.TRANSPARENT, shade(FloatArray(16) { if (it == 0) 0f else 5f }, size, 100.0)!![0])
    }
}
