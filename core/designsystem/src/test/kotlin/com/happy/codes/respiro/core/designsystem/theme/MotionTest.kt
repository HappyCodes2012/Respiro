package com.happy.codes.respiro.core.designsystem.theme

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTest {
    @Test
    fun `animations off means reduced motion`() {
        assertTrue(RespiroMotion.isReduced(0f))
    }

    @Test
    fun `any positive scale keeps motion`() {
        assertFalse(RespiroMotion.isReduced(0.5f))
        assertFalse(RespiroMotion.isReduced(1f))
        assertFalse(RespiroMotion.isReduced(10f))
    }

    @Test
    fun `motion stays quick enough between sets`() {
        assertTrue(RespiroMotion.SHORT < RespiroMotion.MEDIUM)
        assertTrue(RespiroMotion.MEDIUM < RespiroMotion.LONG)
        assertTrue("longest motion must stay under half a second", RespiroMotion.LONG < 500)
    }
}
