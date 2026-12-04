package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PrDetectorTest {

    private fun set(kg: Double, reps: Int) = SetRecord(Weights.fromUnits(kg), reps)

    @Test
    fun `first set is every kind of record`() {
        assertEquals(setOf(PrKind.E1RM, PrKind.REPS), PrDetector.detect(emptyList(), set(100.0, 5)))
    }

    @Test
    fun `heavier triple is a rep record but not an e1RM record`() {
        val history = listOf(set(180.0, 1), set(140.0, 3))
        // 145x3 ~ 158 e1RM stays under the 180 single, but beats the old best triple of 140.
        assertEquals(setOf(PrKind.REPS), PrDetector.detect(history, set(145.0, 3)))
    }

    @Test
    fun `more reps at a weight already done for more reps is no rep record`() {
        val history = listOf(set(120.0, 8))
        assertEquals(emptySet<PrKind>(), PrDetector.detect(history, set(120.0, 5)))
    }

    @Test
    fun `higher estimated max is an e1RM record`() {
        val history = listOf(set(100.0, 5))
        assertEquals(setOf(PrKind.E1RM, PrKind.REPS), PrDetector.detect(history, set(105.0, 5)))
    }

    @Test
    fun `equal set is no record`() {
        assertEquals(emptySet<PrKind>(), PrDetector.detect(listOf(set(100.0, 5)), set(100.0, 5)))
    }
}
