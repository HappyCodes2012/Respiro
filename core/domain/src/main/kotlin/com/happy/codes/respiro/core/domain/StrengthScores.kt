package com.happy.codes.respiro.core.domain

import kotlin.math.exp
import kotlin.math.pow

enum class Sex { MALE, FEMALE }

data class Scores(val dots: Double, val ipfGl: Double, val wilks: Double)

/**
 * Bodyweight-adjusted powerlifting scores. All inputs are kilograms.
 * DOTS (2019), IPF GL points for classic powerlifting (2020) and the original Wilks formula.
 */
object StrengthScores {

    private val DOTS_MALE = doubleArrayOf(-307.75076, 24.0900756, -0.1918759221, 0.0007391293, -0.000001093)
    private val DOTS_FEMALE = doubleArrayOf(-57.96288, 13.6175032, -0.1126655495, 0.0005158568, -0.0000010706)

    private val WILKS_MALE = doubleArrayOf(-216.0475144, 16.2606339, -0.002388645, -0.00113732, 7.01863e-06, -1.291e-08)
    private val WILKS_FEMALE = doubleArrayOf(594.31747775582, -27.23842536447, 0.82112226871, -0.00930733913, 4.731582e-05, -9.054e-08)

    /** Returns null for non-positive or non-finite inputs. */
    fun of(totalKg: Double, bodyweightKg: Double, sex: Sex): Scores? {
        if (!totalKg.isFinite() || !bodyweightKg.isFinite() || totalKg <= 0 || bodyweightKg <= 0) return null
        return Scores(dots(totalKg, bodyweightKg, sex), ipfGl(totalKg, bodyweightKg, sex), wilks(totalKg, bodyweightKg, sex))
    }

    fun dots(total: Double, bw: Double, sex: Sex): Double {
        val clamped = bw.coerceIn(40.0, if (sex == Sex.MALE) 210.0 else 150.0)
        return total * 500.0 / poly(if (sex == Sex.MALE) DOTS_MALE else DOTS_FEMALE, clamped)
    }

    fun ipfGl(total: Double, bw: Double, sex: Sex): Double {
        val (a, b, c) = if (sex == Sex.MALE) Triple(1199.72839, 1025.18162, 0.00921) else Triple(610.32796, 1045.59282, 0.03048)
        return total * 100.0 / (a - b * exp(-c * bw))
    }

    fun wilks(total: Double, bw: Double, sex: Sex): Double =
        total * 500.0 / poly(if (sex == Sex.MALE) WILKS_MALE else WILKS_FEMALE, bw)

    private fun poly(k: DoubleArray, x: Double): Double = k.indices.sumOf { k[it] * x.pow(it) }
}
