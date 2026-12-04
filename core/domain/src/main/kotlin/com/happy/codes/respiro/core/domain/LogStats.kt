package com.happy.codes.respiro.core.domain

/**
 * A logged set as the domain sees it. [weight] is in centi-units of [unit], the unit it was
 * logged in; everything below converts to the unit being displayed before comparing.
 */
data class LogEntry(
    val id: Long,
    val lift: Lift,
    val weight: Long,
    val unit: WeightUnit,
    val reps: Int,
    /** RPE × 2, or null. */
    val rpeHalves: Int? = null,
    val note: String? = null,
    /** Local calendar day as epoch day. */
    val day: Long,
    val createdAt: Long,
    /** A custom variation of [lift] ("Pause squat"); null for the competition lift itself. */
    val variation: String? = null,
) {
    /** The competition lift itself, the one maxes, charts, scores and meets are about. */
    val isMain: Boolean get() = variation == null

    val rpe: Double? get() = rpeHalves?.let { it / 2.0 }

    fun weightIn(target: WeightUnit): Long = Weights.convert(weight, unit, target)

    /** Estimated max in whole units of [target], or null when reps are out of the formulas' range. */
    fun e1rm(target: WeightUnit): Double? = OneRepMax.estimate(Weights.toUnits(weightIn(target)), reps)?.average
}

data class DayGroup(val day: Long, val entries: List<LogEntry>)

data class LiftSummary(
    /** Best estimated max, in units of the display unit. */
    val bestE1rm: Double,
    /** Change of the best e1RM over [LogStats.TREND_DAYS]; null with no data that old. */
    val change: Double?,
    /** Heaviest set ever logged. */
    val heaviest: LogEntry,
)

data class ChartPoint(val day: Long, val e1rm: Double)

object LogStats {
    const val TREND_DAYS = 30L

    /** Groups newest-first entries by day, keeping their order. */
    fun byDay(entries: List<LogEntry>): List<DayGroup> =
        entries.groupBy { it.day }.map { (day, list) -> DayGroup(day, list) }

    /** Best e1RM, its change over the last [TREND_DAYS] and the heaviest set; null for no usable sets. */
    fun summary(all: List<LogEntry>, unit: WeightUnit, today: Long): LiftSummary? {
        // A pause squat max isn't a squat max: only the competition lift counts here.
        val entries = all.filter { it.isMain }
        val best = entries.mapNotNull { it.e1rm(unit) }.maxOrNull() ?: return null
        val before = entries.filter { it.day <= today - TREND_DAYS }.mapNotNull { it.e1rm(unit) }.maxOrNull()
        val heaviest = entries.maxWith(compareBy<LogEntry> { it.weightIn(unit) }.thenBy { it.reps })
        return LiftSummary(best, before?.let { best - it }, heaviest)
    }

    /**
     * Ids of sets that set a new best e1RM for their lift (or their variation, judged on its own)
     * at the time they were logged.
     * Judged oldest first, so deleting or editing later sets never takes a badge away from
     * an earlier one.
     */
    fun prIds(entries: List<LogEntry>, unit: WeightUnit): Set<Long> {
        val ids = mutableSetOf<Long>()
        entries.groupBy { it.lift to it.variation }.values.forEach { lift ->
            val history = mutableListOf<SetRecord>()
            lift.sortedWith(compareBy<LogEntry> { it.day }.thenBy { it.createdAt }.thenBy { it.id }).forEach { e ->
                val record = SetRecord(e.weightIn(unit), e.reps)
                if (PrKind.E1RM in PrDetector.detect(history, record)) ids += e.id
                history += record
            }
        }
        return ids
    }

    /** Would [candidate] be a new best e1RM against [history] (same lift and variation)? For the PR moment. */
    fun isE1rmPr(history: List<LogEntry>, candidate: LogEntry, unit: WeightUnit): Boolean =
        PrKind.E1RM in PrDetector.detect(
            history.filter { it.lift == candidate.lift && it.variation == candidate.variation }.map { SetRecord(it.weightIn(unit), it.reps) },
            SetRecord(candidate.weightIn(unit), candidate.reps),
        )

    /** Best e1RM per day from [fromDay] on, oldest first: one point per training day. */
    fun chart(entries: List<LogEntry>, unit: WeightUnit, fromDay: Long = Long.MIN_VALUE): List<ChartPoint> =
        entries
            .filter { it.isMain && it.day >= fromDay }
            .groupBy { it.day }
            .mapNotNull { (day, list) -> list.mapNotNull { it.e1rm(unit) }.maxOrNull()?.let { ChartPoint(day, it) } }
            .sortedBy { it.day }

    /** Best e1RM for each lift that has one, in units of [unit]. */
    fun bestByLift(entries: List<LogEntry>, unit: WeightUnit): Map<Lift, Double> =
        entries.filter { it.isMain }.groupBy { it.lift }
            .mapNotNull { (lift, list) -> list.mapNotNull { it.e1rm(unit) }.maxOrNull()?.let { lift to it } }
            .toMap()
}
