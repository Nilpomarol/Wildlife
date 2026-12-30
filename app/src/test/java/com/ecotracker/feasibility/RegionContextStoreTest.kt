package com.wildlife.feasibility

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RegionContextStoreTest {
    private lateinit var store: RegionContextStore

    @Before fun setUp() {
        store = RegionContextStore(ApplicationProvider.getApplicationContext<Context>())
        store.clear()
    }

    @After fun tearDown() { store.clear() }

    @Test fun `browsing another guide does not change current region`() {
        val installed = setOf("mediterranean_europe", "east_africa", "caribbean")
        val current = store.recordLocation(
            latitude = 41.3874,
            longitude = 2.1686,
            locatedAtMs = 100,
            isCurrentFix = true,
            installedRegionKeys = installed,
        )

        store.selectAlbum("east_africa")

        assertEquals("mediterranean_europe", current.regionKey)
        assertEquals("mediterranean_europe", store.currentRegionKey(installed))
        assertEquals(OpenAlbum("east_africa", OpenAlbumReason.CHOSEN), store.openAlbum(installed))
    }

    @Test fun `fresh app launch returns browsing to current region`() {
        val installed = setOf("mediterranean_europe", "east_africa", "caribbean")
        store.recordLocation(41.3874, 2.1686, 100, true, installed)
        store.selectAlbum("east_africa")

        store.followCurrentRegion()

        assertEquals(OpenAlbum("mediterranean_europe", OpenAlbumReason.HERE), store.openAlbum(installed))
    }

    @Test fun `without a location it opens the last region, or else the last album, and says why`() {
        val installed = setOf("mediterranean_europe", "east_africa", "caribbean")
        assertNull("only the user can say it", store.openAlbum(installed))

        store.selectAlbum("caribbean")
        store.followCurrentRegion()
        assertEquals(OpenAlbum("caribbean", OpenAlbumReason.LAST_ALBUM), store.openAlbum(installed))

        store.recordLocation(41.3874, 2.1686, 100, true, installed)
        store.markCurrentAsLastKnown()
        assertEquals(OpenAlbum("mediterranean_europe", OpenAlbumReason.LAST_REGION), store.openAlbum(installed))
    }

    @Test fun `unsupported location does not silently choose the first guide`() {
        val installed = setOf("mediterranean_europe", "east_africa", "caribbean")
        val current = store.recordLocation(
            latitude = 35.6762,
            longitude = 139.6503,
            locatedAtMs = 100,
            isCurrentFix = true,
            installedRegionKeys = installed,
        )

        assertEquals(CurrentRegionSource.UNAVAILABLE, current.source)
        assertNull(store.currentRegionKey(installed))
        assertNull(store.openAlbum(installed))

        store.selectAlbum("caribbean")
        store.followCurrentRegion()
        assertEquals(OpenAlbum("caribbean", OpenAlbumReason.NO_ALBUM_HERE), store.openAlbum(installed))
    }

    @Test fun `a prior current fix becomes explicitly last known when no fresh fix exists`() {
        val installed = setOf("mediterranean_europe")
        store.recordLocation(41.3874, 2.1686, 100, true, installed)

        store.markCurrentAsLastKnown()

        assertEquals(CurrentRegionSource.LAST_KNOWN_FIX, store.currentRegion().source)
        assertEquals("mediterranean_europe", store.currentRegionKey(installed))
    }

    @Test fun `the app has the colours of where the phone is, or of the latest sighting`() {
        assertEquals("caribbean", appRegion("caribbean", loading = false, latestSighting = "east_africa", last = null))
        assertEquals("east_africa", appRegion(null, loading = false, latestSighting = "east_africa", last = "caribbean"))
        assertEquals("caribbean", appRegion(null, loading = true, latestSighting = null, last = "caribbean"))
        assertNull(appRegion(null, loading = false, latestSighting = null, last = "caribbean"))
    }
}
