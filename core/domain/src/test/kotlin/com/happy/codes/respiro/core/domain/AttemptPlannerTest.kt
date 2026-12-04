package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttemptPlannerTest {

    @Test
    fun `attempts round down to the federation increment`() {
        val a = AttemptPlanner.plan(200.0, Federation.IPF)!!
        assertEquals(180.0, a.first, 1e-9) // 182 -> 180
        assertEquals(190.0, a.second, 1e-9) // 192 -> 190
        assertEquals(200.0, a.third, 1e-9) // 202 -> 200
    }

    @Test
    fun `attempts always rise`() {
        val a = AttemptPlanner.plan(20.0, Federation.USAPL)!!
        assertTrue(a.first < a.second && a.second < a.third)
    }

    @Test
    fun `custom percents`() {
        val a = AttemptPlanner.plan(100.0, Federation.USPA, Triple(90, 95, 100))!!
        assertEquals(listOf(90.0, 95.0, 100.0), a.all)
    }

    @Test
    fun `invalid max gives null`() {
        assertNull(AttemptPlanner.plan(0.0, Federation.IPF))
    }
}
