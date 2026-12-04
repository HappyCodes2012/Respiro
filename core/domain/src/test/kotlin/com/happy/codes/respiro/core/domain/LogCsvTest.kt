package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogCsvTest {

    private val day = LocalDate.of(2026, 12, 2).toEpochDay()

    @Test
    fun `rows are oldest first with escaped notes`() {
        val later = LogEntry(2, Lift.BENCH, 10000, WeightUnit.KG, 5, null, "felt \"easy\", fast", day, 2, variation = "Close, grip")
        val earlier = LogEntry(1, Lift.SQUAT, 15250, WeightUnit.KG, 3, 16, null, day - 1, 1)
        val lines = LogCsv.build(listOf(later, earlier)).trim().lines()
        assertEquals(LogCsv.HEADER, lines[0])
        assertTrue(lines[1], lines[1].startsWith("2026-12-01,squat,,152.5,kg,3,8,"))
        assertTrue(lines[1], lines[1].endsWith(","))
        assertTrue(lines[2], lines[2].startsWith("2026-12-02,bench,\"Close, grip\",100,kg,5,,"))
        assertTrue(lines[2], lines[2].endsWith(",\"felt \"\"easy\"\", fast\""))
        assertEquals(3, lines.size)
    }

    @Test
    fun `empty log is just the header`() {
        assertEquals(LogCsv.HEADER, LogCsv.build(emptyList()).trim())
    }
}
