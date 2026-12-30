package com.wildlife.feasibility.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.wildlife.feasibility.AlbumSeries
import com.wildlife.feasibility.CatalogueText
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.InstalledRegionalAchievement
import com.wildlife.feasibility.InstalledRegionalCatalogue
import com.wildlife.feasibility.InstalledRegionalTaxon
import com.wildlife.feasibility.game.GameContent
import com.wildlife.feasibility.game.RegionGuide
import java.io.File
import org.json.JSONObject

/**
 * The read-only species guides shipped inside the app.
 *
 * Everything is read once and kept, so call it away from the main thread the first time. The app
 * shares one instance, from [get].
 */
class Catalogue internal constructor(private val context: Context) {
    private val database: SQLiteDatabase by lazy {
        SQLiteDatabase.openDatabase(installedFile().path, null, SQLiteDatabase.OPEN_READONLY)
    }

    /** The regions that have a guide, in display order. */
    val guides: List<InstalledRegionalCatalogue> by lazy {
        rows(
            "SELECT region_key, catalogue_version FROM catalogue_version " +
                "JOIN region USING (region_key) ORDER BY display_order",
        ) { it.getString(0) to it.getString(1) }
            .map { (key, version) ->
                InstalledRegionalCatalogue(key, regionNames.getValue(key), version)
            }
    }

    /** The names of all 24 regions, including those without a guide. */
    val regionTexts: Map<String, CatalogueText> by lazy {
        rows("SELECT region_key, names_json FROM region") { it.getString(0) to it.getString(1).names() }.toMap()
    }

    /** The same names in English, for the screens that are not translated yet. */
    val regionNames: Map<String, String> by lazy { regionTexts.mapValues { it.value.english } }

    /** The series of every album, in order. */
    val series: List<AlbumSeries> by lazy {
        rows("SELECT series_key, animal_group, names_json FROM series ORDER BY display_order") {
            AlbumSeries(it.getString(0), it.getString(1), it.getString(2).names())
        }
    }

    val groupOfSeries: Map<String, String> by lazy { series.associate { it.key to it.group } }

    /** The key of the series for each family, order and class. */
    private val seriesRules: Map<String, String> by lazy {
        val rules = context.assets.open("series-rules.json").bufferedReader().use { it.readText() }
        val series = JSONObject(rules).getJSONArray("series")
        buildMap {
            repeat(series.length()) { i ->
                val row = series.getJSONObject(i)
                for (rank in listOf("families", "orders", "classes")) {
                    val names = row.optJSONArray(rank) ?: continue
                    repeat(names.length()) { put(names.getString(it), row.getString("key")) }
                }
            }
        }
    }

    /** The series of a species that no catalogue has, by the same rules as `series_of` in `tools/album.py`. */
    fun seriesOf(lineage: Lineage): String? =
        listOfNotNull(lineage.family, lineage.taxonOrder, lineage.taxonClass).firstNotNullOfOrNull(seriesRules::get)

    private val taxaByRegion: Map<String, List<InstalledRegionalTaxon>> by lazy {
        rows(
            "SELECT region_key, t.taxon_id, ca.common_name, en.common_name, scientific_name, " +
                "encounter_rarity, taxonomy_json, series_key, album_number " +
                "FROM regional_taxon JOIN taxon t USING (taxon_id) " +
                "LEFT JOIN taxon_name ca ON ca.taxon_id = t.taxon_id AND ca.locale = 'ca' " +
                "LEFT JOIN taxon_name en ON en.taxon_id = t.taxon_id AND en.locale = 'en' " +
                "ORDER BY region_key, sort_order",
        ) {
            it.getString(0) to InstalledRegionalTaxon(
                taxonId = it.getLong(1),
                commonName = it.getString(2) ?: it.getString(3) ?: it.getString(4),
                scientificName = it.getString(4),
                rarity = EncounterRarity.valueOf(it.getString(5).uppercase()),
                taxonClass = JSONObject(it.getString(6)).optString("class"),
                seriesKey = it.getString(7),
                albumNumber = it.getInt(8),
                catalanName = it.getString(2),
                englishName = it.getString(3),
            )
        }.groupBy({ it.first }, { it.second })
    }

    private val checklists: Map<String, List<InstalledRegionalAchievement>> by lazy {
        rows(
            "SELECT region_key, achievement_key, taxon_id FROM regional_achievement_taxon ORDER BY sort_order",
        ) { Triple(it.getString(0), it.getString(1), it.getLong(2)) }
            .groupBy({ it.first }, { it.second to it.third })
            .mapValues { (_, entries) ->
                entries.groupBy({ it.first }, { it.second })
                    .map { (key, taxa) -> InstalledRegionalAchievement(key, taxa.toSet()) }
            }
    }

    /** Images of every species in the catalogue. */
    val images: Map<Long, SpeciesImages> by lazy {
        rows(
            "SELECT a.taxon_id, a.media_type, a.match_rank, a.matched_taxon_name, a.creator, " +
                "a.licence_code, a.source_url, large.direct_url, small.direct_url, large.height >= large.width " +
                "FROM media_asset a " +
                "JOIN media_variant large ON large.asset_id = a.asset_id AND large.variant = 'detail' " +
                "JOIN media_variant small ON small.asset_id = a.asset_id AND small.variant = 'thumbnail' " +
                "ORDER BY a.asset_id",
        ) {
            Triple(
                it.getLong(0),
                it.getString(1),
                SpeciesImage(
                    url = it.getString(7),
                    thumbnailUrl = it.getString(8),
                    author = it.getString(4),
                    licence = it.getString(5),
                    sourceUrl = it.getString(6),
                    shownTaxon = it.getString(3),
                    shownRank = it.getString(2),
                    upright = it.getInt(9) == 1,
                ),
            )
        }.groupBy { it.first }.mapValues { (_, images) ->
            SpeciesImages(
                photo = images.firstOrNull { it.second == "photo" }?.third,
                silhouettes = images.filter { it.second == "silhouette" }
                    .map { it.third }
                    .sortedBy { SILHOUETTE_RANKS.indexOf(it.shownRank) },
            )
        }
    }

    val speciesCount: Int by lazy { taxaByRegion.values.flatten().distinctBy { it.taxonId }.size }

    fun taxa(regionKey: String): List<InstalledRegionalTaxon> = taxaByRegion[regionKey].orEmpty()

    fun achievements(regionKey: String): List<InstalledRegionalAchievement> =
        checklists[regionKey].orEmpty()

    /** The species that the Red List of the IUCN says are vulnerable, endangered or critically endangered. */
    val threatened: Set<Long> by lazy {
        rows("SELECT taxon_id FROM taxon_conservation WHERE authority LIKE 'IUCN%' AND status IN ('VU', 'EN', 'CR')") { it.getLong(0) }.toSet()
    }

    /** Everything the catalogue knows about one species, or null if it does not describe it. */
    fun species(taxonId: Long): SpeciesInfo? = rows(
        "SELECT t.scientific_name, $COMMON_NAME, t.taxonomy_json, d.summary, d.source_url, c.status " +
            "FROM taxon t " +
            "LEFT JOIN taxon_description d ON d.taxon_id = t.taxon_id AND d.locale = 'en' " +
            // Other lists use codes with another meaning, or are about one country.
            "LEFT JOIN taxon_conservation c ON c.taxon_id = t.taxon_id AND c.authority LIKE 'IUCN%' " +
            "WHERE t.taxon_id = $taxonId",
    ) {
        val taxonomy = JSONObject(it.getString(2))
        SpeciesInfo(
            taxonId = taxonId,
            scientificName = it.getString(0),
            commonName = it.getString(1),
            taxonClass = taxonomy.optString("class").ifEmpty { null },
            family = taxonomy.optString("family").ifEmpty { null },
            summary = it.getString(3),
            wikipediaUrl = it.getString(4),
            conservationStatus = it.getString(5),
            images = images[taxonId] ?: SpeciesImages(),
        )
    }.firstOrNull()

    fun gameContent(): GameContent {
        val ids = JSONObject(
            context.assets.open("catalogues/inaturalist-ids.json").bufferedReader().use { it.readText() },
        )
        return GameContent(
            guides = guides.map { guide ->
                val lists = achievements(guide.regionKey).associate { it.label to it.taxonIds }
                RegionGuide(
                    regionKey = guide.regionKey,
                    rarity = taxa(guide.regionKey).associate { it.taxonId to it.rarity },
                    essentials = lists["essentials"].orEmpty(),
                    icons = lists["icons"].orEmpty(),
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

    private fun String.names() = JSONObject(this).let { CatalogueText(it.getString("ca"), it.getString("en")) }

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

    companion object {
        /** The Catalan name of taxon `t`, or else the English one, or else null. */
        private const val COMMON_NAME =
            "(SELECT common_name FROM taxon_name n WHERE n.taxon_id = t.taxon_id " +
                "AND locale IN ('ca', 'en') ORDER BY locale LIMIT 1)"

        private val SILHOUETTE_RANKS = listOf("species", "genus", "family", "order")

        @Volatile private var instance: Catalogue? = null

        fun get(context: Context): Catalogue = instance ?: synchronized(this) {
            instance ?: Catalogue(context.applicationContext).also { instance = it }
        }
    }
}
