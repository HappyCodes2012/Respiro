package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogStatsTest {

    private var nextId = 1L
    private fun set(
        kg: Double,
        reps: Int,
        day: Long,
        lift: Lift = Lift.SQUAT,
        unit: WeightUnit = WeightUnit.KG,
    ) = LogEntry(nextId++, lift, Weights.fromUnits(kg), unit, reps, day = day, createdAt = day * 1000 + nextId)

    private fun e1rm(kg: Double, reps: Int) = OneRepMax.estimate(kg, reps)!!.average

    @Test
    fun `summary gives best e1RM, 30 day change and heaviest set`() {
        val old = set(130.0, 5, day = 100)
        val recent = set(140.0, 5, day = 140)
        val heavy = set(150.0, 1, day = 141)
        val s = LogStats.summary(listOf(heavy, recent, old), WeightUnit.KG, today = 141)!!
        assertEquals(e1rm(140.0, 5), s.bestE1rm, 1e-9)
        assertEquals(e1rm(140.0, 5) - e1rm(130.0, 5), s.change!!, 1e-9)
        assertEquals(heavy, s.heaviest)
    }

    @Test
    fun `no change without data older than the window`() {
        val s = LogStats.summary(listOf(set(100.0, 5, day = 10)), WeightUnit.KG, today = 12)!!
        assertNull(s.change)
    }

    @Test
    fun `no summary without sets`() {
        assertNull(LogStats.summary(emptyList(), WeightUnit.KG, today = 1))
    }

    @Test
    fun `sets logged in lb are converted before comparing`() {
        val kgSet = set(100.0, 5, day = 1)
        val lbSet = set(250.0, 5, day = 2, unit = WeightUnit.LB) // ~113.4 kg
        val s = LogStats.summary(listOf(lbSet, kgSet), WeightUnit.KG, today = 2)!!
        assertEquals(lbSet, s.heaviest)
        assertTrue(s.bestE1rm > e1rm(113.0, 5))
    }

    @Test
    fun `PR badges are judged oldest first and per lift`() {
        val a = set(100.0, 5, day = 1)
        val b = set(95.0, 5, day = 2)
        val c = set(105.0, 5, day = 3)
        val bench = set(60.0, 5, day = 3, lift = Lift.BENCH)
        val prs = LogStats.prIds(listOf(c, bench, b, a), WeightUnit.KG)
        assertEquals(setOf(a.id, c.id, bench.id), prs)
    }

    @Test
    fun `isE1rmPr compares against history`() {
        val history = listOf(set(100.0, 5, day = 1))
        assertTrue(LogStats.isE1rmPr(history, set(102.5, 5, day = 2), WeightUnit.KG))
        assertFalse(LogStats.isE1rmPr(history, set(100.0, 4, day = 2), WeightUnit.KG))
    }

    @Test
    fun `chart has one point per day, oldest first, from the window start`() {
        val d1a = set(100.0, 5, day = 1)
        val d1b = set(110.0, 3, day = 1)
        val d5 = set(105.0, 5, day = 5)
        val d9 = set(107.5, 5, day = 9)
        val points = LogStats.chart(listOf(d9, d5, d1b, d1a), WeightUnit.KG, fromDay = 2)
        assertEquals(listOf(5L, 9L), points.map { it.day })
        val all = LogStats.chart(listOf(d9, d5, d1b, d1a), WeightUnit.KG)
        assertEquals(maxOf(e1rm(100.0, 5), e1rm(110.0, 3)), all.first().e1rm, 1e-9)
    }

    @Test
    fun `best by lift and grouping by day`() {
        val s1 = set(100.0, 5, day = 2)
        val s2 = set(90.0, 5, day = 2)
        val d = set(150.0, 3, day = 1, lift = Lift.DEADLIFT)
        val best = LogStats.bestByLift(listOf(s1, s2, d), WeightUnit.KG)
        assertEquals(setOf(Lift.SQUAT, Lift.DEADLIFT), best.keys)
        assertEquals(e1rm(150.0, 3), best.getValue(Lift.DEADLIFT), 1e-9)
        val days = LogStats.byDay(listOf(s1, s2, d))
        assertEquals(listOf(2L, 1L), days.map { it.day })
        assertEquals(listOf(s1, s2), days.first().entries)
    }

    @Test
    fun `variations get their own PRs and stay out of the main lift's numbers`() {
        val squat = set(140.0, 5, day = 1)
        val pause = set(150.0, 3, day = 2).copy(variation = "Pause squat")
        val pause2 = set(145.0, 3, day = 3).copy(variation = "Pause squat")
        val all = listOf(pause2, pause, squat)
        assertEquals(e1rm(140.0, 5), LogStats.summary(all, WeightUnit.KG, today = 3)!!.bestE1rm, 1e-9)
        assertEquals(e1rm(140.0, 5), LogStats.bestByLift(all, WeightUnit.KG).getValue(Lift.SQUAT), 1e-9)
        assertEquals(listOf(1L), LogStats.chart(all, WeightUnit.KG).map { it.day })
        // First squat and first pause squat are both records; the lighter pause squat is not.
        assertEquals(setOf(squat.id, pause.id), LogStats.prIds(all, WeightUnit.KG))
        // A pause squat is judged against pause squats only.
        assertTrue(LogStats.isE1rmPr(listOf(squat), set(100.0, 3, day = 4).copy(variation = "Pause squat"), WeightUnit.KG))
    }
}
