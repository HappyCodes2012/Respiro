package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateCalculatorTest {

    private fun kg(v: Double) = Weights.fromUnits(v)

    private val standardKg = listOf(
        PlateStock(kg(25.0), 4),
        PlateStock(kg(20.0), 2),
        PlateStock(kg(15.0), 2),
        PlateStock(kg(10.0), 2),
        PlateStock(kg(5.0), 2),
        PlateStock(kg(2.5), 2),
        PlateStock(kg(1.25), 2),
    )

    private fun loaded(target: Double, bar: Double = 20.0, inv: List<PlateStock> = standardKg) =
        PlateCalculator.calculate(kg(target), kg(bar), inv) as PlateResult.Loaded

    @Test
    fun `exact load uses heaviest plates first`() {
        val r = loaded(100.0)
        assertEquals(listOf(kg(25.0), kg(15.0)), r.perSide)
        assertEquals(0L, r.remainder)
        assertTrue(r.exact)
        assertEquals(kg(100.0), r.total)
    }

    @Test
    fun `fractional plates are used`() {
        val r = loaded(102.5)
        assertEquals(listOf(kg(25.0), kg(15.0), kg(1.25)), r.perSide)
        assertTrue(r.exact)
    }

    @Test
    fun `bar only needs no plates`() {
        val r = loaded(20.0)
        assertTrue(r.perSide.isEmpty())
        assertTrue(r.exact)
    }

    @Test
    fun `target below bar is reported`() {
        val r = PlateCalculator.calculate(kg(15.0), kg(20.0), standardKg)
        assertEquals(PlateResult.BelowBar(kg(20.0)), r)
    }

    @Test
    fun `unachievable weight loads the closest lower weight and reports remainder`() {
        val r = loaded(101.0)
        assertEquals(kg(100.0), r.total)
        assertEquals(kg(1.0), r.remainder)
        assertTrue(!r.exact)
    }

    @Test
    fun `respects limited plate counts`() {
        val inv = listOf(PlateStock(kg(20.0), 1), PlateStock(kg(10.0), 3))
        // per side 50: one 20 + three 10s
        val r = loaded(120.0, inv = inv)
        assertEquals(listOf(kg(20.0), kg(10.0), kg(10.0), kg(10.0)), r.perSide)
        assertTrue(r.exact)
    }

    @Test
    fun `finds exact combination that greedy would miss`() {
        val inv = listOf(PlateStock(kg(15.0), 1), PlateStock(kg(10.0), 2))
        // per side 20: greedy picks 15 and gets stuck; 10 + 10 is exact
        val r = loaded(60.0, inv = inv)
        assertEquals(listOf(kg(10.0), kg(10.0)), r.perSide)
        assertTrue(r.exact)
    }

    @Test
    fun `prefers fewer plates when several combinations are exact`() {
        val inv = listOf(PlateStock(kg(20.0), 1), PlateStock(kg(10.0), 2), PlateStock(kg(5.0), 4))
        val r = loaded(60.0, inv = inv)
        assertEquals(listOf(kg(20.0)), r.perSide)
    }

    @Test
    fun `beyond inventory capacity loads everything`() {
        val inv = listOf(PlateStock(kg(20.0), 1))
        val r = loaded(200.0, inv = inv)
        assertEquals(listOf(kg(20.0)), r.perSide)
        assertEquals(kg(60.0), r.total)
        assertEquals(kg(140.0), r.remainder)
    }

    @Test
    fun `empty inventory only loads the bar`() {
        val r = loaded(60.0, inv = emptyList())
        assertTrue(r.perSide.isEmpty())
        assertEquals(kg(40.0), r.remainder)
    }

    @Test
    fun `pound plates work the same way`() {
        val lb = listOf(
            PlateStock(Weights.fromUnits(45.0), 4),
            PlateStock(Weights.fromUnits(25.0), 2),
            PlateStock(Weights.fromUnits(10.0), 2),
            PlateStock(Weights.fromUnits(5.0), 2),
            PlateStock(Weights.fromUnits(2.5), 2),
        )
        val r = PlateCalculator.calculate(Weights.fromUnits(225.0), Weights.fromUnits(45.0), lb) as PlateResult.Loaded
        assertEquals(listOf(Weights.fromUnits(45.0), Weights.fromUnits(45.0)), r.perSide)
        assertTrue(r.exact)
    }
}
