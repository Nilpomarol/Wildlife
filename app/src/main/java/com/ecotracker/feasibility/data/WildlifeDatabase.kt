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
import java.time.LocalDate
import java.time.ZoneId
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
) {
    /** The day it was seen, as midnight on this phone, for sorting and showing dates. */
    val observedDateMs: Long?
        get() = observedOn?.let {
            LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
}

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

class PlaceIdsConverter {
    @TypeConverter
    fun toText(ids: List<Long>): String = ids.joinToString(",")

    @TypeConverter
    fun fromText(text: String): List<Long> =
        if (text.isEmpty()) emptyList() else text.split(',').map(String::toLong)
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
        if (current?.userId != userId) clear()
        val account = current?.takeIf { it.userId == userId }?.copy(login = login)
            ?: Account(userId, login)
        saveAccount(account)
        return account
    }

    @Transaction
    suspend fun clear() {
        deleteAllObservations()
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
    ],
    version = 3,
)
@TypeConverters(PlaceIdsConverter::class)
abstract class WildlifeDatabase : RoomDatabase() {
    abstract fun dao(): WildlifeDao

    companion object {
        const val NAME = "wildlife.db"

        fun open(context: Context): WildlifeDatabase =
            Room.databaseBuilder(context.applicationContext, WildlifeDatabase::class.java, NAME)
                .addMigrations(ADD_MAP_AND_SPECIES, ASK_NAMES_AGAIN)
                .build()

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
