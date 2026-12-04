package com.happy.codes.respiro.core.domain

import kotlin.math.floor

/**
 * Meet federations the attempt planner supports. Attempts are declared in kilograms in all three;
 * [incrementKg] is the smallest jump a declared attempt may use.
 * TODO(verify): confirm USAPL / USPA minimum increments against the current rulebooks before release.
 */
enum class Federation(val incrementKg: Double) {
    IPF(2.5),
    USAPL(2.5),
    USPA(2.5),
}

enum class Lift { SQUAT, BENCH, DEADLIFT }

data class Attempts(val first: Double, val second: Double, val third: Double) {
    val all: List<Double> get() = listOf(first, second, third)
}

object AttemptPlanner {
    /** Opener 90%, second 96%, third 100% of the current max (the design's defaults). */
    val DEFAULT_PERCENTS = Triple(90, 96, 100)

    /** Meet equipment: 20 kg bar, 2.5 kg collars each side, calibrated kg plates. All in centi-kg. */
    val MEET_BAR = Weights.fromUnits(25.0)
    val MEET_PLATES = listOf(25.0 to 10, 20.0 to 2, 15.0 to 2, 10.0 to 2, 5.0 to 2, 2.5 to 2, 1.25 to 2, 0.5 to 2, 0.25 to 2)
        .map { (w, p) -> PlateStock(Weights.fromUnits(w), p) }

    /**
     * Suggests three attempts from [maxKg], each rounded DOWN to the federation's increment
     * (an opener you can't make costs more than one 2.5 kg short), and always strictly rising.
     */
    fun plan(maxKg: Double, federation: Federation, percents: Triple<Int, Int, Int> = DEFAULT_PERCENTS): Attempts? {
        if (!maxKg.isFinite() || maxKg <= 0) return null
        val inc = federation.incrementKg
        fun round(p: Int) = floor(maxKg * p / 100.0 / inc) * inc
        val first = round(percents.first).coerceAtLeast(inc)
        val second = round(percents.second).coerceAtLeast(first + inc)
        val third = round(percents.third).coerceAtLeast(second + inc)
        return Attempts(first, second, third)
    }
}
