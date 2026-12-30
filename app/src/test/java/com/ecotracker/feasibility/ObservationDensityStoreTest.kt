package com.wildlife.feasibility

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ObservationDensityStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val requests = mutableListOf<URL>()
    private var now = System.currentTimeMillis()

    @Before fun setUp() = store().clear().let { }

    private fun store(vararg squares: String) = ObservationDensityStore(
        context,
        ReadOnlyHttpClient({ url ->
            requests += url
            Connection(url, """{"grid": [], "data": {${squares.withIndex().joinToString("") { (i, it) -> """"$i": {"id": 77$i, $it}, """ }}"": {}}}""")
        }, sleeper = {}),
        { now },
    )

    private fun offline() = ObservationDensityStore(context, ReadOnlyHttpClient({ Connection(it, null) }, sleeper = {}), { now })

    private fun ObservationDensityStore.ask(taxon: Long, bounds: GeoBounds = CATALONIA, pastYear: Boolean = false) =
        runBlocking { load(taxon, bounds, pastYear) }

    @Test fun `every square is kept with its number, and nothing else`() {
        val store = store(BARCELONA, MADRID)
        val cells = listOf(ObservationDensityCell(41.2, 2.4, 2609), ObservationDensityCell(40.3, -3.8, 1))
        assertEquals(cells, store.ask(42))
        assertEquals(cells, store.ask(42))
        assertEquals("the second time it is on the phone", 1, requests.size)

        val url = requests.single().toString()
        assertTrue(url, url.startsWith("https://api.inaturalist.org/v1/grid/4/8/5.grid.json?") && "quality_grade=research" in url)
        assertFalse(url, "d1=" in url)
        val stored = File(context.filesDir, "observation_density_v2").listFiles()!!.single().readText()
        assertFalse(stored, "77" in stored)
    }

    @Test fun `the past year is another question, and so is another part of the world`() {
        now = Instant.parse("2026-12-29T10:00:00Z").toEpochMilli()
        val store = store(BARCELONA)
        store.ask(42)
        store.ask(42, pastYear = true)
        assertTrue("d1=2025-12-29" in requests.last().toString())
        assertEquals(2, requests.size)
        // One more tile, and the one that both have is already here.
        store.ask(42, CATALONIA.copy(west = -3))
        assertEquals(3, requests.size)
    }

    @Test fun `a region is covered without too many questions`() {
        fun tiles(west: Int, south: Int, east: Int, north: Int) = ObservationDensityStore.tiles(GeoBounds(west, south, east, north))
        assertEquals(8, tiles(-32, 27, 35, 48).size)
        assertEquals(setOf(4), tiles(-32, 27, 35, 48).map { it.zoom }.toSet())
        assertEquals(listOf(ObservationDensityStore.Tile(4, 8, 7)), tiles(0, 0, 22, 21))
        for (big in listOf(tiles(-180, -90, 180, 90), tiles(-180, 41, 180, 82))) assertTrue(big.size in 1..12)
    }

    @Test fun `without a connection an old answer is still good, and none is not nobody`() {
        assertNull(offline().ask(42))
        assertEquals(emptyList<ObservationDensityCell>(), store().ask(42))
        assertEquals("nobody is also remembered", emptyList<ObservationDensityCell>(), offline().ask(42))
        store(BARCELONA).ask(7)
        now += 31L * 24 * 60 * 60 * 1000
        assertEquals(1, offline().ask(7)?.size)
        assertEquals(1, offline().stored(7, CATALONIA, pastYear = false)?.size)
        assertNull(offline().stored(7, CATALONIA, pastYear = true))
    }

    @Test fun `what arrives after deleting everything is not kept`() {
        val store = ObservationDensityStore(context, ReadOnlyHttpClient({ url ->
            store().clear()
            Connection(url, """{"data": {"1": {$BARCELONA}}}""")
        }), { now })
        assertEquals(1, store.ask(42)?.size)
        assertNull(store.stored(42, CATALONIA, pastYear = false))
    }

    private class Connection(url: URL, private val answer: String?) : HttpURLConnection(url) {
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun getResponseCode() = if (answer == null) throw IOException("offline") else 200
        override fun getInputStream() = ByteArrayInputStream(answer!!.toByteArray())
    }

    private companion object {
        val CATALONIA = GeoBounds(0, 41, 4, 43)
        const val BARCELONA = """"latitude": 41.2, "longitude": 2.4, "cellCount": 2609"""
        const val MADRID = """"latitude": 40.3, "longitude": -3.8, "cellCount": 1"""
    }
}
