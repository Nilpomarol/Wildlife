package com.wildlife.feasibility.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WildlifeDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** Room itself checks that the upgraded tables match the ones it would create today. */
    @Test
    fun `upgrading keeps the account and its observations, and asks for them again`() = runBlocking {
        createVersion1().use { old ->
            old.execSQL("INSERT INTO account (userId, login, lastFullSyncAtMs, historySeen) VALUES (1, 'robin', 5, 1)")
            old.execSQL(
                "INSERT INTO observation (id, uuid, updatedAtMs, qualityGrade, captive, obscured, placeIds) " +
                    "VALUES (7, 'seven', 0, 'research', 0, 0, '')",
            )
        }

        val database = WildlifeDatabase.open(context)
        val dao = database.dao()

        assertEquals(Account(1, "robin", historySeen = true), dao.observeAccount().first())
        assertEquals(listOf(7L), dao.observeObservations().first().map(Observation::id))
        dao.hideFromMap("seven")
        assertEquals(listOf("seven"), dao.observeHiddenFromMap().first())
        dao.savePlaceNames(listOf(PlaceName("41.38,2.16", "ca", "Barcelona", null, null, null)))
        dao.savePhotoPlaces(listOf(PhotoPlace("2026-05-12T09:30", 41.4, 2.2)))
        dao.clear()
        assertEquals(emptyList<PhotoPlace>(), dao.observePhotoPlaces().first())
        assertEquals("they say where the user has been", emptyList<PlaceName>(), dao.observePlaceNames().first())
        database.close()
    }

    /** Built from the exported description of version 1, exactly as that version created it. */
    private fun createVersion1(): SQLiteDatabase {
        val schema = JSONObject(
            File("schemas/com.wildlife.feasibility.data.WildlifeDatabase/1.json").readText(),
        ).getJSONObject("database")
        val file = context.getDatabasePath(WildlifeDatabase.NAME).apply { parentFile!!.mkdirs() }
        return SQLiteDatabase.openOrCreateDatabase(file, null).apply {
            schema.getJSONArray("entities").objects().forEach { table ->
                val name = table.getString("tableName")
                execSQL(table.getString("createSql").replace("\${TABLE_NAME}", name))
                table.optJSONArray("indices")?.objects().orEmpty().forEach {
                    execSQL(it.getString("createSql").replace("\${TABLE_NAME}", name))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            repeat(setup.length()) { execSQL(setup.getString(it)) }
            version = 1
        }
    }

    private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
}
