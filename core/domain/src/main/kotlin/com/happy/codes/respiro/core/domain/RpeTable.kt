package com.happy.codes.respiro.core.domain

/**
 * Estimated max from weight, reps and RPE using the common RPE chart (Tuchscherer).
 * Reps and reps-in-reserve add up to "effective reps"; the chart gives the share of 1RM
 * those effective reps represent at RPE 10.
 */
object RpeTable {
    const val MIN_RPE = 6.5
    const val MAX_RPE = 10.0
    const val MAX_REPS = 10

    /** % of 1RM at RPE 10, for effective reps 1.0, 1.5, 2.0 … 13.5. */
    private val PERCENT = doubleArrayOf(
        100.0, 97.8, 95.5, 93.9, 92.2, 90.7, 89.2, 87.8, 86.3, 85.0,
        83.7, 82.4, 81.1, 79.9, 78.6, 77.4, 76.2, 75.1, 73.9, 72.3,
        70.7, 69.4, 68.0, 66.7, 65.3, 64.0,
    )

    /** Share of 1RM (0..1) that [reps] at [rpe] represents, or null outside the chart. */
    fun percent(reps: Int, rpe: Double): Double? {
        if (reps !in 1..MAX_REPS || rpe < MIN_RPE || rpe > MAX_RPE) return null
        val halves = (rpe * 2).let { if (it % 1.0 != 0.0) return null else it.toInt() }
        val index = (reps - 1) * 2 + (20 - halves)
        return PERCENT.getOrNull(index)?.div(100.0)
    }

    fun estimate(weight: Double, reps: Int, rpe: Double): Double? {
        if (!weight.isFinite() || weight <= 0) return null
        return percent(reps, rpe)?.let { weight / it }
    }
}
