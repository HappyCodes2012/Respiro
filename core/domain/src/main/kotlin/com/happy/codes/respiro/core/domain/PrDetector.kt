package com.happy.codes.respiro.core.domain

/** A logged set reduced to what records are judged on. Weight in centi-units of one unit. */
data class SetRecord(val weight: Long, val reps: Int) {
    /** Average of the three 1RM formulas, as on the 1RM tab; null when reps are out of range. */
    val e1rm: Double? get() = OneRepMax.estimate(Weights.toUnits(weight), reps)?.average
}

enum class PrKind {
    /** Best estimated max for the lift. */
    E1RM,
    /** Heaviest weight ever done for this many reps (or more). */
    REPS,
}

object PrDetector {

    /** Records [candidate] breaks against [history] (the lift's earlier sets). First set ever = both. */
    fun detect(history: List<SetRecord>, candidate: SetRecord): Set<PrKind> {
        val kinds = mutableSetOf<PrKind>()
        val best = history.mapNotNull { it.e1rm }.maxOrNull()
        val mine = candidate.e1rm
        if (mine != null && (best == null || mine > best + EPSILON)) kinds += PrKind.E1RM

        val bestAtReps = history.filter { it.reps >= candidate.reps }.maxOfOrNull { it.weight }
        if (bestAtReps == null || candidate.weight > bestAtReps) kinds += PrKind.REPS
        return kinds
    }

    private const val EPSILON = 1e-6
}
