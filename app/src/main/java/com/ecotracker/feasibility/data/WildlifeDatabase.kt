package com.wildlife.feasibility.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** The iNaturalist account being followed. The table holds at most one row. */
@Entity(tableName = "account")
data class Account(
    @PrimaryKey val userId: Long,
    val login: String,
    val lastSyncedAtMs: Long? = null,
    val lastFullSyncAtMs: Long? = null,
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
)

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

    @Query("SELECT * FROM observation ORDER BY observedOn DESC, id DESC")
    fun observeObservations(): Flow<List<Observation>>

    @Query("SELECT id FROM observation")
    suspend fun observationIds(): List<Long>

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
     * Applies one complete sync, or nothing at all.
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
        saveObservations(observations)
        // Older Android versions allow at most 999 values in one SQL statement.
        removedIds.chunked(500).forEach { deleteObservations(it) }
        saveAccount(
            account.copy(
                lastSyncedAtMs = syncedAtMs,
                lastFullSyncAtMs = if (full) syncedAtMs else account.lastFullSyncAtMs,
            ),
        )
        return true
    }
}

@Database(entities = [Account::class, Observation::class], version = 1)
@TypeConverters(PlaceIdsConverter::class)
abstract class WildlifeDatabase : RoomDatabase() {
    abstract fun dao(): WildlifeDao

    companion object {
        fun open(context: Context): WildlifeDatabase =
            Room.databaseBuilder(context.applicationContext, WildlifeDatabase::class.java, "wildlife.db")
                .build()
    }
}
