package com.wildlife.feasibility

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-notnight")
class AppSettingsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val settings = AppSettings(context)

    private fun Context.look() = getString(R.string.language) to
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES)

    @Test
    fun `the phone decides until the user chooses`() {
        assertEquals("ca" to false, context.withAppSettings().look())

        settings.theme = ThemeChoice.DARK
        settings.language = "en"

        assertEquals("en-GB" to true, context.withAppSettings().look())
        assertEquals("the rest of the phone does not change", "ca" to false, context.look())

        settings.theme = ThemeChoice.SYSTEM
        settings.language = null

        assertEquals("ca" to false, context.withAppSettings().look())
    }

    @Test
    fun `the main screen opens with them`() {
        settings.theme = ThemeChoice.DARK
        settings.language = "en"

        assertEquals("en-GB" to true, Robolectric.buildActivity(MainActivity::class.java).get().look())
    }

    @Test
    fun `the name is of one account, and an empty one goes back`() {
        val profile = ProgressionStore(ApplicationProvider.getApplicationContext())
        profile.chooseName(1, "  Nora ")
        assertEquals("Nora" to null, profile.name(1) to profile.name(2))
        profile.chooseName(1, " ")
        assertEquals(null, profile.name(1))
    }

    @Test
    fun `the search remembers the last six species, each once`() = runBlocking {
        val recent = RecentSearchStore(context)
        assertEquals(emptyList<Long>(), recent.taxa.first())
        (1L..7L).forEach(recent::opened)
        recent.opened(3)
        assertEquals(listOf<Long>(3, 7, 6, 5, 4, 2), recent.taxa.first())
        recent.clear()
        assertEquals(emptyList<Long>(), recent.taxa.first())
    }

    @Test
    fun `every rank of the rules has an emblem`() {
        assertEquals(GeneratedProgressionConfig.levels.map { it.key }, Rank.entries.map { it.key })
    }

    @Test
    fun `the age of the data is in whole days`() {
        fun age(syncedAtMs: Long?) = RecordsUiState(syncedAtMs = syncedAtMs).dataAge(nowMs = 10 * DAY_MS)

        assertNull(age(null))
        assertEquals(0, age(10 * DAY_MS - 1))
        assertEquals(0, age(9 * DAY_MS + 1))
        assertEquals(9, age(DAY_MS))
        assertEquals("the clock of the phone was moved back", 0, age(20 * DAY_MS))
    }

    private companion object {
        const val DAY_MS = 24L * 60 * 60 * 1_000
    }
}
