package com.wildlife.feasibility.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.game.GameContent
import com.wildlife.feasibility.game.RegionGuide
import java.io.File
import org.json.JSONObject

/** The read-only species guides shipped inside the app. */
class Catalogue(private val context: Context) {
    private val database: SQLiteDatabase by lazy {
        SQLiteDatabase.openDatabase(installedFile().path, null, SQLiteDatabase.OPEN_READONLY)
    }

    fun gameContent(): GameContent {
        val rarity = rows(
            "SELECT region_key, taxon_id, encounter_rarity FROM regional_taxon",
        ) { Triple(it.getString(0), it.getLong(1), it.getString(2)) }
            .groupBy({ it.first }, { it.second to EncounterRarity.valueOf(it.third.uppercase()) })
        val checklists = rows(
            "SELECT region_key, achievement_key, taxon_id FROM regional_achievement_taxon",
        ) { (it.getString(0) to it.getString(1)) to it.getLong(2) }
            .groupBy({ it.first }, { it.second })
        val ids = JSONObject(
            context.assets.open("catalogues/inaturalist-ids.json").bufferedReader().use { it.readText() },
        )
        return GameContent(
            guides = rows(
                "SELECT region_key FROM catalogue_version JOIN region USING (region_key) ORDER BY display_order",
            ) { it.getString(0) }.map { region ->
                RegionGuide(
                    regionKey = region,
                    rarity = rarity[region].orEmpty().toMap(),
                    essentials = checklists[region to "essentials"].orEmpty().toSet(),
                    icons = checklists[region to "icons"].orEmpty().toSet(),
                )
            },
            placeRegions = ids.getJSONObject("place_regions").byId { getString(it) },
            renamedTaxa = ids.getJSONObject("renamed_taxa").byId { getLong(it) },
        )
    }

    private fun <T> rows(sql: String, read: (Cursor) -> T): List<T> =
        database.rawQuery(sql, null).use { cursor ->
            List(cursor.count) { cursor.moveToNext(); read(cursor) }
        }

    private fun <T> JSONObject.byId(value: JSONObject.(String) -> T): Map<Long, T> =
        keys().asSequence().associate { it.toLong() to value(it) }

    /** SQLite cannot read inside the APK, so each installed app version unpacks one copy. */
    private fun installedFile(): File = synchronized(Catalogue::class.java) {
        val installed = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        val folder = File(context.noBackupFilesDir, "catalogue")
        val file = File(folder, "$installed.sqlite")
        if (!file.exists()) {
            folder.deleteRecursively()
            folder.mkdirs()
            val partial = File(folder, "partial")
            context.assets.open("catalogues/catalogue.sqlite").use { source ->
                partial.outputStream().use(source::copyTo)
            }
            check(partial.renameTo(file)) { "The species guides could not be unpacked." }
        }
        file
    }
}
