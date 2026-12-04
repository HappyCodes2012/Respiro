package com.happy.codes.respiro.core.domain.repository

import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.LogEntry
import com.happy.codes.respiro.core.domain.NewSets
import kotlinx.coroutines.flow.Flow

/**
 * The training log. Every set is free and unlimited to log; Pro only adds views on top.
 * Entries the storage can't read (an unknown lift or unit) are skipped rather than crashing.
 */
interface LogRepository {
    val all: Flow<List<LogEntry>>

    /** The most recently logged set of any lift: what "Log set" repeats when rest is over. */
    val latest: Flow<LogEntry?>

    fun lift(lift: Lift): Flow<List<LogEntry>>

    /** Today as an epoch day, in the user's time zone. */
    fun today(): Long

    suspend fun last(lift: Lift): LogEntry?

    /** Logs today's sets and returns their ids, first set first. */
    suspend fun add(new: NewSets): List<Long>

    /** Logs one more set exactly like [entry], today. */
    suspend fun repeat(entry: LogEntry): List<Long>

    suspend fun update(entry: LogEntry)

    suspend fun delete(id: Long)

    /** Puts a deleted set back exactly as it was (for Undo); it gets a new id. */
    suspend fun restore(entry: LogEntry)

    companion object {
        const val MAX_SETS = 20
    }
}
