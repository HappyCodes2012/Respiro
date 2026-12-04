package com.happy.codes.respiro.core.domain

import kotlin.math.roundToLong

/** One step of a warm-up scheme: a share of the work weight (or the empty bar when [percent] is null) for [reps]. */
data class WarmupStep(val percent: Int?, val reps: Int) {
    val barOnly: Boolean get() = percent == null

    companion object {
        fun bar(reps: Int) = WarmupStep(null, reps)
        fun of(percent: Int, reps: Int) = WarmupStep(percent, reps)
    }
}

data class WarmupScheme(val name: String, val steps: List<WarmupStep>) {
    companion object {
        /** Bar ×10 → 40% ×5 → 60% ×3 → 80% ×2 → 90% ×1. The free scheme. */
        val STANDARD = WarmupScheme(
            name = "",
            steps = listOf(
                WarmupStep.bar(10),
                WarmupStep.of(40, 5),
                WarmupStep.of(60, 3),
                WarmupStep.of(80, 2),
                WarmupStep.of(90, 1),
            ),
        )
        const val MAX_STEPS = 10
    }
}

/** A warm-up set ready to load: [weight] is the whole bar total, [perSide] the plates on one side. */
data class WarmupSet(val step: WarmupStep, val weight: Long, val perSide: List<Long>)

object WarmupGenerator {

    /**
     * Turns [scheme] into loadable sets for [work]. Each percentage is rounded to the nearest
     * load the inventory can make in steps of two of the smallest plate, never below [bar] and
     * never above [work]. [bar] is the empty bar plus collars when the user loads them.
     */
    fun generate(work: Long, bar: Long, inventory: List<PlateStock>, scheme: WarmupScheme): List<WarmupSet> {
        if (work < bar) return emptyList()
        val smallest = inventory.filter { it.pairs > 0 && it.weight > 0 }.minOfOrNull { it.weight } ?: return emptyList()
        val step = smallest * 2
        return scheme.steps.map { s ->
            val target = if (s.percent == null) bar else roundToStep(work * s.percent / 100.0, bar, step).coerceIn(bar, work)
            when (val r = PlateCalculator.calculate(target, bar, inventory)) {
                is PlateResult.Loaded -> WarmupSet(s, r.total, r.perSide)
                is PlateResult.BelowBar -> WarmupSet(s, bar, emptyList())
            }
        }
    }

    private fun roundToStep(value: Double, bar: Long, step: Long): Long {
        val above = value - bar
        if (above <= 0) return bar
        return bar + (above / step).roundToLong() * step
    }
}
