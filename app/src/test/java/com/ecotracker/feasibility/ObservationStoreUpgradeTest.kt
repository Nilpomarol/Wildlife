package com.wildlife.feasibility

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ObservationStoreUpgradeTest {
    @Test
    fun `opens beside a newer store left by an earlier build and leaves it untouched`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.openOrCreateDatabase(ObservationStore.RETIRED_DATABASE, Context.MODE_PRIVATE, null).use {
            it.version = 10
        }

        ObservationStore(context).use { assertEquals(emptyList<Any>(), it.observations(1)) }

        val path = context.getDatabasePath(ObservationStore.RETIRED_DATABASE).path
        SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READONLY).use {
            assertEquals(10, it.version)
        }
    }
}
