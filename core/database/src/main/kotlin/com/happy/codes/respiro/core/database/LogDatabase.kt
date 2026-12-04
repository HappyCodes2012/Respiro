package com.happy.codes.respiro.core.database

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * One logged set. Several identical sets logged together are stored as one row each, so
 * history, PRs and counts never need to unpack a "sets" column.
 *
 * [weight] is in centi-units of [unit], the unit the set was logged in: switching kg/lb in
 * Settings never rewrites the log, and readers convert for display.
 */
@Entity(tableName = "logged_set", indices = [Index(value = ["lift", "day"])])
data class LoggedSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** A [com.happy.codes.respiro.core.domain.Lift] name; free text later for custom lifts. */
    val lift: String,
    val weight: Long,
    /** A [com.happy.codes.respiro.core.domain.WeightUnit] name. */
    val unit: String,
    val reps: Int,
    /** RPE × 2 (8.5 → 17), so half steps stay exact; null when not given. */
    val rpeHalves: Int? = null,
    val note: String? = null,
    /** Local calendar day ([java.time.LocalDate.toEpochDay]) the set belongs to. */
    val day: Long,
    /** Wall-clock millis, orders sets within a day. */
    val createdAt: Long,
    /** A Pro custom variation of [lift] ("Pause squat"); null for the competition lift. Added in v2. */
    val variation: String? = null,
)

@Dao
interface LogDao {
    @Query("SELECT * FROM logged_set WHERE lift = :lift ORDER BY day DESC, createdAt DESC, id DESC")
    fun observeLift(lift: String): Flow<List<LoggedSet>>

    @Query("SELECT * FROM logged_set ORDER BY day DESC, createdAt DESC, id DESC")
    fun observeAll(): Flow<List<LoggedSet>>

    @Query("SELECT * FROM logged_set ORDER BY day DESC, createdAt DESC, id DESC LIMIT 1")
    fun observeLatest(): Flow<LoggedSet?>

    @Query("SELECT * FROM logged_set WHERE lift = :lift ORDER BY day DESC, createdAt DESC, id DESC LIMIT 1")
    suspend fun last(lift: String): LoggedSet?

    @Insert
    suspend fun insertAll(sets: List<LoggedSet>): List<Long>

    @Update
    suspend fun update(set: LoggedSet)

    @Query("DELETE FROM logged_set WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(
    entities = [LoggedSet::class],
    version = 2,
    exportSchema = true,
    // v2 adds the nullable variation column; Room migrates existing logs in place.
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class LogDatabase : RoomDatabase() {
    abstract fun logDao(): LogDao

    companion object {
        const val NAME = "respiro-log.db"

        fun build(context: Context): LogDatabase =
            Room.databaseBuilder(context.applicationContext, LogDatabase::class.java, NAME).build()
    }
}
