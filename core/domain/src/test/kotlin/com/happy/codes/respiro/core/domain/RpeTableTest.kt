package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RpeTableTest {

    @Test
    fun `single at RPE 10 is the max`() {
        assertEquals(1.0, RpeTable.percent(1, 10.0)!!, 1e-9)
        assertEquals(200.0, RpeTable.estimate(200.0, 1, 10.0)!!, 1e-9)
    }

    @Test
    fun `one rep in reserve shifts the chart by one rep`() {
        assertEquals(RpeTable.percent(4, 10.0), RpeTable.percent(3, 9.0))
        assertEquals(RpeTable.percent(6, 10.0), RpeTable.percent(5, 9.0))
    }

    @Test
    fun `known chart values`() {
        assertEquals(0.955, RpeTable.percent(1, 9.0)!!, 1e-9)
        assertEquals(0.811, RpeTable.percent(5, 8.0)!!, 1e-9)
        assertEquals(0.640, RpeTable.percent(10, 6.5)!!, 1e-9)
    }

    @Test
    fun `out of chart is null`() {
        assertNull(RpeTable.percent(0, 9.0))
        assertNull(RpeTable.percent(11, 9.0))
        assertNull(RpeTable.percent(5, 6.0))
        assertNull(RpeTable.percent(5, 9.25))
        assertNull(RpeTable.estimate(-5.0, 5, 8.0))
    }
}
