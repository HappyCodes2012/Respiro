package com.happy.codes.respiro.core.domain.usecase

import com.happy.codes.respiro.core.domain.LogEntry
import com.happy.codes.respiro.core.domain.LogStats
import com.happy.codes.respiro.core.domain.NewSets
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.repository.LogRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** What logging sets produced, for the PR moment and the confirmation. */
data class LoggedSets(
    /** Ids of the new sets, first set first. */
    val ids: List<Long>,
    /** The set as it was logged (id 0): its e1RM is what the PR message shows. */
    val entry: LogEntry,
    /** True when the set beats every earlier e1RM of the same lift and variation. */
    val isPr: Boolean,
    /** Best e1RM of the lift before this set; null for variations and a lift's first set. */
    val previousBest: Double?,
)

/** Logs [NewSets] and tells whether they set an e1RM PR, judged against the log before they were added. */
class LogSetsUseCase @Inject constructor(private val log: LogRepository) {

    suspend operator fun invoke(new: NewSets, displayUnit: WeightUnit): LoggedSets {
        val history = log.lift(new.lift).first()
        val entry = LogEntry(0, new.lift, new.weight, new.unit, new.reps, new.rpeHalves, null, log.today(), 0, new.variation)
        val isPr = LogStats.isE1rmPr(history, entry, displayUnit)
        val previousBest = if (entry.isMain) LogStats.bestByLift(history, displayUnit)[new.lift] else null
        val ids = log.add(new)
        return LoggedSets(ids, entry, isPr, previousBest)
    }
}
