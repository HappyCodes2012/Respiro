package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WarmupTest {

    private fun kg(v: Double) = Weights.fromUnits(v)

    private val standardKg = listOf(25.0 to 4, 20.0 to 2, 15.0 to 2, 10.0 to 2, 5.0 to 2, 2.5 to 2, 1.25 to 2)
        .map { (w, p) -> PlateStock(kg(w), p) }

    @Test
    fun `standard ramp to 140 matches the design`() {
        val sets = WarmupGenerator.generate(kg(140.0), kg(20.0), standardKg, WarmupScheme.STANDARD)
        assertEquals(listOf(20.0, 55.0, 85.0, 112.5, 125.0).map(::kg), sets.map { it.weight })
        assertEquals(listOf(10, 5, 3, 2, 1), sets.map { it.step.reps })
        assertEquals(emptyList<Long>(), sets[0].perSide)
        assertEquals(listOf(kg(15.0), kg(2.5)), sets[1].perSide)
        assertEquals(listOf(kg(25.0), kg(5.0), kg(2.5)), sets[2].perSide)
        assertEquals(listOf(kg(25.0), kg(20.0), kg(1.25)), sets[3].perSide)
        assertEquals(listOf(kg(25.0), kg(25.0), kg(2.5)), sets[4].perSide)
    }

    @Test
    fun `steps never go above the work weight or below the bar`() {
        val scheme = WarmupScheme("x", listOf(WarmupStep.of(5, 5), WarmupStep.of(100, 1)))
        val sets = WarmupGenerator.generate(kg(60.0), kg(20.0), standardKg, scheme)
        assertEquals(kg(20.0), sets[0].weight)
        assertEquals(kg(60.0), sets[1].weight)
    }

    @Test
    fun `collars count as part of the bar`() {
        val sets = WarmupGenerator.generate(kg(140.0), kg(25.0), standardKg, WarmupScheme.STANDARD)
        assertEquals(kg(25.0), sets[0].weight)
        assertTrue(sets.all { it.weight >= kg(25.0) })
    }

    @Test
    fun `work below the bar gives no sets`() {
        assertTrue(WarmupGenerator.generate(kg(15.0), kg(20.0), standardKg, WarmupScheme.STANDARD).isEmpty())
    }

    @Test
    fun `empty inventory gives no sets`() {
        assertTrue(WarmupGenerator.generate(kg(100.0), kg(20.0), emptyList(), WarmupScheme.STANDARD).isEmpty())
    }
}
