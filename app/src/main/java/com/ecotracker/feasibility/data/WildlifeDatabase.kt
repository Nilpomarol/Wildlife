package com.wildlife.feasibility.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.wildlife.feasibility.NearbyCachePolicy
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.flow.Flow

/** The iNaturalist account being followed. The table holds at most one row. */
@Entity(tableName = "account")
data class Account(
    @PrimaryKey val userId: Long,
    val login: String,
    val lastSyncedAtMs: Long? = null,
    val lastFullSyncAtMs: Long? = null,
    /** Whether the user has seen the summary of what they had already observed when linking. */
    val historySeen: Boolean = false,
)

/** A local copy of one public iNaturalist observation. iNaturalist is always the authority. */
@Entity(tableName = "observation")
data class Observation(
    @PrimaryKey val id: Long,
    val uuid: String,
    /** Local calendar date where it was seen, as `yyyy-MM-dd`. */
    val observedOn: String?,
    /** Exact time, when the observer recorded one. */
    val observedAtMs: Long?,
    val createdAtMs: Long?,
    val updatedAtMs: Long,
    val qualityGrade: String,
    val captive: Boolean,
    /** Public coordinates: approximate when [obscured], null when hidden. */
    val latitude: Double?,
    val longitude: Double?,
    val obscured: Boolean,
    /** iNaturalist places containing the observation, including its country when public. */
    val placeIds: List<Long>,
    val taxonId: Long?,
    /** The species, also for subspecies. Null while identified only to genus or above. */
    val speciesId: Long?,
    val taxonRank: String?,
    val scientificName: String?,
    val commonName: String?,
    val iconicTaxon: String?,
    val photoUrl: String?,
    val photoLicence: String?,
    val photoAttribution: String?,
    /** What the user wrote about it, exactly as iNaturalist has it. */
    val note: String? = null,
    /** The clock where it was seen, as `HH:mm`. [observedAtMs] would give the time on this phone. */
    val observedTime: String? = null,
    /** Width by height of the first photo, so that its space is known before it is downloaded. */
    val photoRatio: Float? = null,
    /** The photos after the first. */
    val otherPhotoUrls: List<String> = emptyList(),
) {
    val photoUrls: List<String> get() = listOfNotNull(photoUrl) + otherPhotoUrls

    /** The day it was seen, as midnight on this phone, for sorting and showing dates. */
    val observedDateMs: Long?
        get() = observedOn?.let {
            LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
}

/** False when the public place is private, or moved on purpose to protect the animal. */
val Observation.hasExactPlace: Boolean get() = latitude != null && longitude != null && !obscured

/**
 * The key of the name of the place in [PlaceName]. Null when the place is not exact or the user
 * hides it, because then it must not be named. About 1 km, so that few names have to be found.
 */
fun Observation.placeKey(hiddenFromMap: Set<String> = emptySet()): String? =
    if (!hasExactPlace || uuid in hiddenFromMap) null else "%.2f,%.2f".format(Locale.ROOT, latitude, longitude)

/** Where and when a photo that the user shared was taken, from the photo itself. [takenAt] is `yyyy-MM-ddTHH:mm`. */
@Entity(tableName = "photo_place")
data class PhotoPlace(@PrimaryKey val takenAt: String, val latitude: Double, val longitude: Double)

/**
 * With the exact place of the user's own photo, when iNaturalist hides the place or moves it to
 * protect the animal. A place that iNaturalist does publish wins: the user may have corrected it there.
 */
internal fun Observation.withOwnPlace(places: Map<String, PhotoPlace>): Observation {
    if (hasExactPlace) return this
    val own = places["${observedOn}T$observedTime"] ?: return this
    val moved = latitude != null && longitude != null &&
        NearbyCachePolicy.distanceKm(latitude, longitude, own.latitude, own.longitude) > MOVED_AT_MOST_KM
    return if (moved) this else copy(latitude = own.latitude, longitude = own.longitude, obscured = false)
}

/** iNaturalist moves a place inside a square of 0.2 degrees. Farther than this, it is another observation. */
private const val MOVED_AT_MOST_KM = 35.0

/** The names the phone gives to a place, from small to large. All null when it knows none. */
@Entity(tableName = "place_name")
data class PlaceName(
    @PrimaryKey val key: String,
    val language: String,
    val locality: String?,
    val district: String?,
    val region: String?,
    val country: String?,
) {
    val label: String? get() = locality ?: district ?: region ?: country
}

/** Where a species of no catalogue belongs, for its place in an album. All null when iNaturalist does not say. */
@Entity(tableName = "lineage")
data class Lineage(@PrimaryKey val taxonId: Long, val taxonClass: String?, val taxonOrder: String?, val family: String?)

enum class NewsType { PUBLIC, RESEARCH_GRADE }

/** Something good that happened to an observation and that the user has not been shown yet. */
@Entity(
    tableName = "news",
    primaryKeys = ["observationId", "type"],
    foreignKeys = [
        ForeignKey(
            entity = Observation::class,
            parentColumns = ["id"],
            childColumns = ["observationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class News(val observationId: Long, val type: NewsType)

/** An observation the user keeps off their own map. This never changes iNaturalist. */
@Entity(
    tableName = "hidden_from_map",
    foreignKeys = [
        ForeignKey(
            entity = Observation::class,
            parentColumns = ["id"],
            childColumns = ["observationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class HiddenFromMap(@PrimaryKey val observationId: Long)

data class ObservationGrade(val id: Long, val qualityGrade: String)

class ListConverters {
    @TypeConverter
    fun toText(ids: List<Long>): String = ids.joinToString(",")

    @TypeConverter
    fun fromText(text: String): List<Long> =
        if (text.isEmpty()) emptyList() else text.split(',').map(String::toLong)

    @TypeConverter
    fun urlsToText(urls: List<String>): String = urls.joinToString(" ")

    @TypeConverter
    fun urlsFromText(text: String): List<String> = if (text.isEmpty()) emptyList() else text.split(' ')
}

@Dao
interface WildlifeDao {
    @Query("SELECT * FROM account LIMIT 1")
    fun observeAccount(): Flow<Account?>

    @Query("SELECT * FROM account LIMIT 1")
    suspend fun account(): Account?

    @Query("SELECT * FROM observation ORDER BY observedOn DESC, observedAtMs DESC, id DESC")
    fun observeObservations(): Flow<List<Observation>>

    @Query("SELECT uuid FROM observation JOIN hidden_from_map ON observationId = id")
    fun observeHiddenFromMap(): Flow<List<String>>

    @Query("INSERT OR IGNORE INTO hidden_from_map SELECT id FROM observation WHERE uuid = :uuid")
    suspend fun hideFromMap(uuid: String)

    @Query("DELETE FROM hidden_from_map WHERE observationId IN (SELECT id FROM observation WHERE uuid = :uuid)")
    suspend fun showOnMap(uuid: String)

    @Query("SELECT * FROM species WHERE taxonId = :taxonId")
    fun observeSpecies(taxonId: Long): Flow<DownloadedSpecies?>

    @Upsert
    suspend fun saveSpecies(species: DownloadedSpecies)

    @Query("DELETE FROM species")
    suspend fun deleteAllSpecies()

    @Query("SELECT * FROM place_name")
    fun observePlaceNames(): Flow<List<PlaceName>>

    @Upsert
    suspend fun savePlaceNames(names: List<PlaceName>)

    @Query("DELETE FROM place_name")
    suspend fun deletePlaceNames()

    @Query("SELECT * FROM photo_place")
    fun observePhotoPlaces(): Flow<List<PhotoPlace>>

    @Upsert
    suspend fun savePhotoPlaces(places: List<PhotoPlace>)

    @Query("DELETE FROM photo_place")
    suspend fun deletePhotoPlaces()

    @Query("SELECT * FROM lineage")
    fun observeLineages(): Flow<List<Lineage>>

    @Upsert
    suspend fun saveLineages(lineages: List<Lineage>)

    @Query("DELETE FROM lineage")
    suspend fun deleteLineages()

    @Query("SELECT id, qualityGrade FROM observation")
    suspend fun grades(): List<ObservationGrade>

    @Query("SELECT * FROM news")
    fun observeNews(): Flow<List<News>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addNews(news: List<News>)

    @Delete
    suspend fun deleteNews(news: List<News>)

    @Query("UPDATE account SET historySeen = 1")
    suspend fun markHistorySeen()

    @Query("SELECT MAX(updatedAtMs) FROM observation")
    suspend fun latestUpdateMs(): Long?

    @Upsert
    suspend fun saveAccount(account: Account)

    @Upsert
    suspend fun saveObservations(observations: List<Observation>)

    @Query("DELETE FROM observation WHERE id IN (:ids)")
    suspend fun deleteObservations(ids: List<Long>)

    @Query("DELETE FROM observation")
    suspend fun deleteAllObservations()

    @Query("DELETE FROM account")
    suspend fun deleteAccount()

    /** Follows [userId], keeping existing data only when it already belongs to that user. */
    @Transaction
    suspend fun switchAccount(userId: Long, login: String): Account {
        val current = account()
        // Without an account there is nothing but the places of photos shared before linking it.
        if (current != null && current.userId != userId) clear()
        val account = current?.takeIf { it.userId == userId }?.copy(login = login)
            ?: Account(userId, login)
        saveAccount(account)
        return account
    }

    @Transaction
    suspend fun clear() {
        deleteAllObservations()
        // They say where the user has been.
        deletePlaceNames()
        deletePhotoPlaces()
        // They say what the user has seen.
        deleteLineages()
        deleteAccount()
    }

    /**
     * Applies one complete sync, or nothing at all, and records what is worth celebrating.
     * Observations that already existed when the account was linked are history, not news.
     *
     * Returns false when the account changed while the download was running.
     */
    @Transaction
    suspend fun applySync(
        userId: Long,
        observations: List<Observation>,
        removedIds: Collection<Long>,
        syncedAtMs: Long,
        full: Boolean,
    ): Boolean {
        val account = account()?.takeIf { it.userId == userId } ?: return false
        val gradesBefore = grades().associate { it.id to it.qualityGrade }
        saveObservations(observations)
        // Older Android versions allow at most 999 values in one SQL statement.
        removedIds.chunked(500).forEach { deleteObservations(it) }
        val linkedBefore = account.lastFullSyncAtMs != null
        if (linkedBefore) {
            addNews(newsIn(observations.filterNot { it.id in removedIds }, gradesBefore))
        }
        saveAccount(
            account.copy(
                lastSyncedAtMs = syncedAtMs,
                lastFullSyncAtMs = if (full) syncedAtMs else account.lastFullSyncAtMs,
                // A new iNaturalist user has no history to summarise.
                historySeen = account.historySeen || (full && !linkedBefore && observations.isEmpty()),
            ),
        )
        return true
    }
}

private fun newsIn(observations: List<Observation>, gradesBefore: Map<Long, String>): List<News> =
    observations.flatMap { observation ->
        val before = gradesBefore[observation.id]
        buildList {
            if (before == null) add(News(observation.id, NewsType.PUBLIC))
            if (observation.qualityGrade == "research" && before != "research") {
                add(News(observation.id, NewsType.RESEARCH_GRADE))
            }
        }
    }

@Database(
    entities = [
        Account::class,
        Observation::class,
        News::class,
        HiddenFromMap::class,
        DownloadedSpecies::class,
        PlaceName::class,
        Lineage::class,
        PhotoPlace::class,
    ],
    version = 6,
)
@TypeConverters(ListConverters::class)
abstract class WildlifeDatabase : RoomDatabase() {
    abstract fun dao(): WildlifeDao

    companion object {
        const val NAME = "wildlife.db"

        fun open(context: Context): WildlifeDatabase =
            Room.databaseBuilder(context.applicationContext, WildlifeDatabase::class.java, NAME)
                .addMigrations(ADD_MAP_AND_SPECIES, ASK_NAMES_AGAIN, ADD_NOTES_AND_PLACES, ADD_LINEAGES, ADD_PHOTO_PLACES)
                .build()

        private val ADD_PHOTO_PLACES = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) = db.execSQL(
                "CREATE TABLE photo_place (takenAt TEXT NOT NULL PRIMARY KEY, latitude REAL NOT NULL, longitude REAL NOT NULL)",
            )
        }

        private val ADD_LINEAGES = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) = db.execSQL(
                "CREATE TABLE lineage (taxonId INTEGER NOT NULL PRIMARY KEY, taxonClass TEXT, taxonOrder TEXT, family TEXT)",
            )
        }

        /** The next sync downloads everything again, now with the notes, times and all the photos. */
        private val ADD_NOTES_AND_PLACES = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE observation ADD COLUMN note TEXT")
                db.execSQL("ALTER TABLE observation ADD COLUMN observedTime TEXT")
                db.execSQL("ALTER TABLE observation ADD COLUMN photoRatio REAL")
                db.execSQL("ALTER TABLE observation ADD COLUMN otherPhotoUrls TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE place_name (`key` TEXT NOT NULL PRIMARY KEY, language TEXT NOT NULL, " +
                        "locality TEXT, district TEXT, region TEXT, country TEXT)",
                )
                db.execSQL("UPDATE account SET lastFullSyncAtMs = NULL")
            }
        }

        /** Names were stored in English. The next sync downloads everything again, in Catalan. */
        private val ASK_NAMES_AGAIN = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE account SET lastFullSyncAtMs = NULL")
                db.execSQL("UPDATE species SET downloadedAtMs = 0")
            }
        }

        private val ADD_MAP_AND_SPECIES = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE hidden_from_map (observationId INTEGER NOT NULL PRIMARY KEY, " +
                        "FOREIGN KEY (observationId) REFERENCES observation (id) ON DELETE CASCADE)",
                )
                db.execSQL(
                    "CREATE TABLE species (taxonId INTEGER NOT NULL PRIMARY KEY, " +
                        "scientificName TEXT NOT NULL, commonName TEXT, taxonClass TEXT, family TEXT, " +
                        "summary TEXT, wikipediaUrl TEXT, conservationStatus TEXT, photoUrl TEXT, " +
                        "photoAuthor TEXT, photoLicence TEXT, photoSourceUrl TEXT, " +
                        "downloadedAtMs INTEGER NOT NULL)",
                )
            }
        }
    }
}
