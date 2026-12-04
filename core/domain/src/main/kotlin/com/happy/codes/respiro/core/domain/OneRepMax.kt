package com.happy.codes.respiro.core.domain

import kotlin.math.pow

enum class OneRmFormula { EPLEY, BRZYCKI, LOMBARDI }

data class OneRmEstimate(
    val byFormula: Map<OneRmFormula, Double>,
    val average: Double,
    /** False when reps exceed [OneRepMax.RELIABLE_MAX_REPS]; formulas diverge past that. */
    val reliable: Boolean,
)

data class PercentRow(val percent: Int, val weight: Double)

object OneRepMax {
    const val MAX_REPS = 30
    const val RELIABLE_MAX_REPS = 12
    val DEFAULT_PERCENTS = listOf(100, 95, 90, 85, 80, 75, 70, 65, 60, 55, 50)

    fun formula(formula: OneRmFormula, weight: Double, reps: Int): Double {
        if (reps == 1) return weight
        return when (formula) {
            OneRmFormula.EPLEY -> weight * (1 + reps / 30.0)
            OneRmFormula.BRZYCKI -> weight * 36.0 / (37.0 - reps)
            OneRmFormula.LOMBARDI -> weight * reps.toDouble().pow(0.10)
        }
    }

    /** Returns null for non-positive weight or reps outside 1..[MAX_REPS]. */
    fun estimate(weight: Double, reps: Int): OneRmEstimate? {
        if (!weight.isFinite() || weight <= 0.0 || reps !in 1..MAX_REPS) return null
        val byFormula = OneRmFormula.entries.associateWith { formula(it, weight, reps) }
        return OneRmEstimate(
            byFormula = byFormula,
            average = byFormula.values.average(),
            reliable = reps <= RELIABLE_MAX_REPS,
        )
    }

    fun percentTable(oneRm: Double, percents: List<Int> = DEFAULT_PERCENTS): List<PercentRow> =
        percents.map { PercentRow(it, oneRm * it / 100.0) }
}
