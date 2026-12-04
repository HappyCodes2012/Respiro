package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OneRepMaxTest {

    private val delta = 0.01

    @Test
    fun `single rep returns the lifted weight for every formula`() {
        val result = OneRepMax.estimate(weight = 140.0, reps = 1)!!
        OneRmFormula.entries.forEach { assertEquals(140.0, result.byFormula.getValue(it), delta) }
        assertEquals(140.0, result.average, delta)
    }

    @Test
    fun `epley matches reference value`() {
        // 100 * (1 + 5/30) = 116.67
        assertEquals(116.67, OneRepMax.formula(OneRmFormula.EPLEY, 100.0, 5), delta)
    }

    @Test
    fun `brzycki matches reference value`() {
        // 100 * 36 / (37 - 5) = 112.5
        assertEquals(112.5, OneRepMax.formula(OneRmFormula.BRZYCKI, 100.0, 5), delta)
    }

    @Test
    fun `lombardi matches reference value`() {
        // 100 * 5^0.10 = 117.46
        assertEquals(117.46, OneRepMax.formula(OneRmFormula.LOMBARDI, 100.0, 5), delta)
    }

    @Test
    fun `average is the mean of all formulas`() {
        val result = OneRepMax.estimate(100.0, 5)!!
        val expected = result.byFormula.values.average()
        assertEquals(expected, result.average, 1e-9)
    }

    @Test
    fun `estimates above twelve reps are flagged unreliable`() {
        assertTrue(OneRepMax.estimate(100.0, 12)!!.reliable)
        assertFalse(OneRepMax.estimate(100.0, 13)!!.reliable)
    }

    @Test
    fun `invalid input returns null`() {
        assertNull(OneRepMax.estimate(0.0, 5))
        assertNull(OneRepMax.estimate(-10.0, 5))
        assertNull(OneRepMax.estimate(100.0, 0))
        assertNull(OneRepMax.estimate(100.0, OneRepMax.MAX_REPS + 1))
        assertNull(OneRepMax.estimate(Double.NaN, 5))
    }

    @Test
    fun `percent table scales the one rep max`() {
        val table = OneRepMax.percentTable(200.0)
        assertEquals(100, table.first().percent)
        assertEquals(200.0, table.first().weight, delta)
        assertEquals(160.0, table.first { it.percent == 80 }.weight, delta)
        assertEquals(50, table.last().percent)
    }
}
