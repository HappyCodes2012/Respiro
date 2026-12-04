package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeightsTest {

    @Test
    fun `parses dot and comma decimals`() {
        assertEquals(10250L, Weights.parse("102.5"))
        assertEquals(10250L, Weights.parse("102,5"))
        assertEquals(13L, Weights.parse("0,125"))
    }

    @Test
    fun `rounds to two decimals half up`() {
        assertEquals(13L, Weights.parse("0.125"))
        assertEquals(12L, Weights.parse("0.124"))
    }

    @Test
    fun `accepts integers, leading separator and whitespace`() {
        assertEquals(10000L, Weights.parse("100"))
        assertEquals(50L, Weights.parse(",5"))
        assertEquals(10000L, Weights.parse(" 100 "))
        assertEquals(10000L, Weights.parse("100."))
    }

    @Test
    fun `rejects malformed input`() {
        assertNull(Weights.parse(""))
        assertNull(Weights.parse(" "))
        assertNull(Weights.parse("."))
        assertNull(Weights.parse("1.000,5"))
        assertNull(Weights.parse("1,2,3"))
        assertNull(Weights.parse("-5"))
        assertNull(Weights.parse("abc"))
        assertNull(Weights.parse("1e3"))
        assertNull(Weights.parse("100001"))
    }

    @Test
    fun `converts between kilograms and pounds`() {
        assertEquals(22046L, Weights.convert(10000L, WeightUnit.KG, WeightUnit.LB))
        assertEquals(4536L, Weights.convert(10000L, WeightUnit.LB, WeightUnit.KG))
        assertEquals(10000L, Weights.convert(10000L, WeightUnit.KG, WeightUnit.KG))
    }

    @Test
    fun `fromUnits and toUnits round trip`() {
        assertEquals(125L, Weights.fromUnits(1.25))
        assertEquals(1.25, Weights.toUnits(125L), 0.0)
    }
}
