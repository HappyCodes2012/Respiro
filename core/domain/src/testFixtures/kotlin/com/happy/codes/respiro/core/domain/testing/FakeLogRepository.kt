package com.happy.codes.respiro.core.domain.testing

import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.LogEntry
import com.happy.codes.respiro.core.domain.NewSets
import com.happy.codes.respiro.core.domain.repository.LogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory log: newest first, like the Room queries. */
class FakeLogRepository(private val day: Long = 100) : LogRepository {
    val entries = MutableStateFlow<List<LogEntry>>(emptyList())
    private var nextId = 1L

    override val all: Flow<List<LogEntry>> = entries
    override val latest: Flow<LogEntry?> = entries.map { it.firstOrNull() }
    override fun lift(lift: Lift): Flow<List<LogEntry>> = entries.map { list -> list.filter { it.lift == lift } }
    override fun today(): Long = day
    override suspend fun last(lift: Lift): LogEntry? = entries.value.firstOrNull { it.lift == lift }

    override suspend fun add(new: NewSets): List<Long> {
        val added = (0 until new.sets.coerceIn(1, LogRepository.MAX_SETS)).map { i ->
            LogEntry(nextId++, new.lift, new.weight, new.unit, new.reps, new.rpeHalves, new.note, day, day * 1000 + i, new.variation)
        }
        entries.value = added.reversed() + entries.value
        return added.map { it.id }
    }

    override suspend fun repeat(entry: LogEntry): List<Long> =
        add(NewSets(entry.lift, entry.weight, entry.unit, entry.reps, 1, entry.rpeHalves, null, entry.variation))

    override suspend fun update(entry: LogEntry) {
        entries.value = entries.value.map { if (it.id == entry.id) entry else it }
    }

    override suspend fun delete(id: Long) {
        entries.value = entries.value.filterNot { it.id == id }
    }

    override suspend fun restore(entry: LogEntry) {
        entries.value = listOf(entry.copy(id = nextId++)) + entries.value
    }
}
