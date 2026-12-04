package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadPlannerTest {

    private fun kg(v: Double) = Weights.fromUnits(v)

    private val standardKg = listOf(25.0 to 4, 20.0 to 2, 15.0 to 2, 10.0 to 2, 5.0 to 2, 2.5 to 2, 1.25 to 2)
        .map { (w, p) -> PlateStock(kg(w), p) }

    @Test
    fun `diff lists additions and removals heaviest first`() {
        val change = LoadPlanner.diff(listOf(kg(25.0), kg(15.0)), listOf(kg(25.0), kg(25.0), kg(5.0)))
        assertEquals(listOf(kg(25.0), kg(5.0)), change.add)
        assertEquals(listOf(kg(15.0)), change.remove)
    }

    @Test
    fun `same load needs no change`() {
        assertTrue(LoadPlanner.diff(listOf(kg(25.0)), listOf(kg(25.0))).none)
    }

    @Test
    fun `session plan matches the design`() {
        val sets = listOf(60.0 to 5, 100.0 to 3, 130.0 to 3, 150.0 to 3, 150.0 to 3).map { (w, r) -> SessionSet(kg(w), r) }
        val plan = LoadPlanner.plan(sets, kg(20.0), standardKg)

        assertEquals(listOf(kg(20.0)), plan[0].change.add)
        assertEquals(PlateChange(listOf(kg(25.0), kg(15.0)), listOf(kg(20.0))), plan[1].change)
        assertEquals(PlateChange(listOf(kg(25.0), kg(5.0)), listOf(kg(15.0))), plan[2].change)
        assertEquals(PlateChange(listOf(kg(15.0)), listOf(kg(5.0))), plan[3].change)
        assertTrue(plan[4].change.none)
    }
}
