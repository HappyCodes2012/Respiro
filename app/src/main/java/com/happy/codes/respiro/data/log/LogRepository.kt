package com.happy.codes.respiro.data.log

import com.happy.codes.respiro.domain.Lift
import com.happy.codes.respiro.domain.LogEntry
import com.happy.codes.respiro.domain.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** What the quick-entry sheet hands over: [sets] identical sets of [weight] × [reps]. */
data class NewSets(
    val lift: Lift,
    val weight: Long,
    val unit: WeightUnit,
    val reps: Int,
    val sets: Int,
    val rpeHalves: Int?,
    val note: String?,
    /** Pro custom variation of [lift]; null for the competition lift. */
    val variation: String? = null,
)

/**
 * The training log. Every set is free and unlimited to log; Pro only adds views on top.
 * Rows with a lift or unit this version doesn't know are skipped rather than crashing.
 */
@Singleton
class LogRepository @Inject constructor(private val dao: LogDao, private val clock: Clock) {

    val all: Flow<List<LogEntry>> = dao.observeAll().map { rows -> rows.mapNotNull { it.toEntry() } }

    /** The most recently logged set of any lift: what "Log set" repeats when rest is over. */
    val latest: Flow<LogEntry?> = dao.observeLatest().map { it?.toEntry() }

    fun lift(lift: Lift): Flow<List<LogEntry>> = dao.observeLift(lift.name).map { rows -> rows.mapNotNull { it.toEntry() } }

    fun today(): Long = LocalDate.now(clock).toEpochDay()

    suspend fun last(lift: Lift): LogEntry? = dao.last(lift.name)?.toEntry()

    /** Logs today's sets and returns their ids, first set first. */
    suspend fun add(new: NewSets): List<Long> {
        val now = clock.millis()
        val day = today()
        val rows = (0 until new.sets.coerceIn(1, MAX_SETS)).map { i ->
            LoggedSet(
                lift = new.lift.name,
                weight = new.weight,
                unit = new.unit.name,
                reps = new.reps,
                rpeHalves = new.rpeHalves,
                note = new.note?.trim()?.takeIf { it.isNotEmpty() },
                day = day,
                // A millisecond apart keeps their order stable within the day.
                createdAt = now + i,
                variation = new.variation?.trim()?.takeIf { it.isNotEmpty() },
            )
        }
        return dao.insertAll(rows)
    }

    /** Logs one more set exactly like [entry], today. */
    suspend fun repeat(entry: LogEntry): List<Long> =
        add(NewSets(entry.lift, entry.weight, entry.unit, entry.reps, 1, entry.rpeHalves, null, entry.variation))

    suspend fun update(entry: LogEntry) = dao.update(entry.toRow())

    suspend fun delete(id: Long) = dao.delete(id)

    /** Puts a deleted set back exactly as it was (for Undo); it gets a new id. */
    suspend fun restore(entry: LogEntry) {
        dao.insertAll(listOf(entry.toRow().copy(id = 0)))
    }

    companion object {
        const val MAX_SETS = 20
    }
}

private fun LoggedSet.toEntry(): LogEntry? {
    val lift = runCatching { Lift.valueOf(lift) }.getOrNull() ?: return null
    val unit = runCatching { WeightUnit.valueOf(unit) }.getOrNull() ?: return null
    return LogEntry(id, lift, weight, unit, reps, rpeHalves, note, day, createdAt, variation)
}

private fun LogEntry.toRow() = LoggedSet(
    id = id,
    lift = lift.name,
    weight = weight,
    unit = unit.name,
    reps = reps,
    rpeHalves = rpeHalves,
    note = note,
    day = day,
    createdAt = createdAt,
    variation = variation,
)
