package com.happy.codes.respiro.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class FormatTest {

    private val es = Locale.forLanguageTag("es-ES")
    private val en = Locale.US

    @Test
    fun `spanish uses decimal comma`() {
        assertEquals("102,5", Format.centi(10250, es))
        assertEquals("1,25", Format.centi(125, es))
    }

    @Test
    fun `english uses decimal point`() {
        assertEquals("102.5", Format.centi(10250, en))
    }

    @Test
    fun `whole numbers have no decimals and no grouping`() {
        assertEquals("100", Format.centi(10000, es))
        assertEquals("1000", Format.centi(100000, en))
    }

    @Test
    fun `durations round up to the next second`() {
        assertEquals("1:30", Format.duration(90_000))
        assertEquals("1:30", Format.duration(89_001))
        assertEquals("0:01", Format.duration(1))
        assertEquals("0:00", Format.duration(0))
        assertEquals("0:00", Format.duration(-5))
        assertEquals("10:00", Format.duration(600_000))
    }
}
