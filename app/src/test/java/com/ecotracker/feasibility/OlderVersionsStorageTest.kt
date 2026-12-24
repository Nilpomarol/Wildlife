package com.wildlife.feasibility

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.WorkManager
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OlderVersionsStorageTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun startWorkManager() = WorkManager.initialize(context, Configuration.Builder().build())

    @Test
    fun `old storage is freed while photos and current data stay`() {
        val old = listOf(
            context.getDatabasePath("wildlife_observations.db"),
            context.getDatabasePath("media-prefetch.db"),
            File(context.filesDir, "reference_media_v2/photo.jpg"),
            File(context.noBackupFilesDir, "regional-catalogue.sqlite"),
            File(context.noBackupFilesDir, "regional-catalogue.sqlite.backup"),
        )
        val kept = listOf(
            File(context.filesDir, "handoffs/taken-with-the-old-camera.jpg"),
            context.getDatabasePath("wildlife.db"),
            File(context.noBackupFilesDir, "catalogue/1.sqlite"),
        )
        (old + kept).forEach { it.apply { parentFile!!.mkdirs() }.writeText("x") }
        context.getSharedPreferences("handoff_markers", 0).edit().putString("a", "b").commit()
        context.getSharedPreferences("wildlife_progression", 0).edit().putString("a", "b").commit()

        assertTrue(LocalDataManager(context).deleteOlderVersionsStorage())

        old.forEach { assertFalse("$it", it.exists()) }
        kept.forEach { assertTrue("$it", it.exists()) }
        assertTrue(context.getSharedPreferences("handoff_markers", 0).all.isEmpty())
        assertEquals("b", context.getSharedPreferences("wildlife_progression", 0).getString("a", null))
        // Runs at every start, so there is usually nothing left to do.
        assertTrue(LocalDataManager(context).deleteOlderVersionsStorage())
    }
}
