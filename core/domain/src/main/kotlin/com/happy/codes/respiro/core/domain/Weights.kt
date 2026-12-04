package com.happy.codes.respiro.core.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToLong

enum class WeightUnit { KG, LB }

/**
 * Weights are stored as whole hundredths of the active unit ("centi-units"):
 * 102.5 kg -> 10250. Plates are physical objects in one unit system, so the
 * plate calculator never needs to convert; conversion only happens when the
 * user switches unit.
 */
object Weights {
    const val SCALE = 100L

    /** Largest weight accepted from user input, in whole units. */
    const val MAX_INPUT_UNITS = 10_000L

    private const val LB_PER_KG = 2.20462262185
    private val INPUT = Regex("""^(\d*)([.,](\d*))?$""")

    fun fromUnits(value: Double): Long = (value * SCALE).roundToLong()

    fun toUnits(centi: Long): Double = centi / SCALE.toDouble()

    /**
     * Parses a user-typed weight. Accepts either `.` or `,` as the decimal separator
     * (so "102,5" and "102.5" both work regardless of locale), rounds half-up to two
     * decimals, and rejects thousands separators, signs, exponents and out-of-range values.
     */
    fun parse(input: String): Long? {
        val match = INPUT.matchEntire(input.trim()) ?: return null
        val whole = match.groupValues[1]
        val fraction = match.groupValues[3]
        if (whole.isEmpty() && fraction.isEmpty()) return null
        val normalized = "${whole.ifEmpty { "0" }}.${fraction.ifEmpty { "0" }}"
        val centi = BigDecimal(normalized)
            .setScale(2, RoundingMode.HALF_UP)
            .movePointRight(2)
            .toLong()
        return centi.takeIf { it <= MAX_INPUT_UNITS * SCALE }
    }

    fun convert(centi: Long, from: WeightUnit, to: WeightUnit): Long = when {
        from == to -> centi
        from == WeightUnit.KG -> (centi * LB_PER_KG).roundToLong()
        else -> (centi / LB_PER_KG).roundToLong()
    }
}
