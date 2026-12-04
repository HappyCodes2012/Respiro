package com.happy.codes.respiro.core.domain.usecase

import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.NewSets
import com.happy.codes.respiro.core.domain.OneRepMax
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.Weights
import com.happy.codes.respiro.core.domain.testing.FakeLogRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogSetsUseCaseTest {

    private val log = FakeLogRepository()
    private val logSets = LogSetsUseCase(log)

    private fun sets(kg: Double, reps: Int, count: Int = 1, variation: String? = null, lift: Lift = Lift.SQUAT) =
        NewSets(lift, Weights.fromUnits(kg), WeightUnit.KG, reps, count, rpeHalves = null, note = null, variation = variation)

    private fun e1rm(kg: Double, reps: Int) = OneRepMax.estimate(kg, reps)!!.average

    @Test
    fun `heavier set beats the old best and reports it`() = runTest {
        logSets(sets(100.0, 5), WeightUnit.KG)
        val result = logSets(sets(110.0, 5), WeightUnit.KG)
        assertTrue(result.isPr)
        assertEquals(e1rm(100.0, 5), result.previousBest!!, 1e-9)
    }

    @Test
    fun `lighter set is not a PR`() = runTest {
        logSets(sets(120.0, 5), WeightUnit.KG)
        assertFalse(logSets(sets(100.0, 5), WeightUnit.KG).isPr)
    }

    @Test
    fun `PR is judged against the log before the new sets`() = runTest {
        logSets(sets(100.0, 5), WeightUnit.KG)
        val result = logSets(sets(110.0, 5, count = 3), WeightUnit.KG)
        assertTrue(result.isPr)
        assertEquals(3, result.ids.size)
        assertEquals(4, log.entries.value.size)
    }

    @Test
    fun `variation PRs only compare with the same variation and have no previous best`() = runTest {
        logSets(sets(200.0, 5), WeightUnit.KG)
        logSets(sets(80.0, 5, variation = "Pause"), WeightUnit.KG)
        val result = logSets(sets(90.0, 5, variation = "Pause"), WeightUnit.KG)
        assertTrue(result.isPr)
        assertNull(result.previousBest)
    }

    @Test
    fun `other lifts do not count`() = runTest {
        logSets(sets(200.0, 5, lift = Lift.DEADLIFT), WeightUnit.KG)
        logSets(sets(100.0, 5), WeightUnit.KG)
        val result = logSets(sets(105.0, 5), WeightUnit.KG)
        assertTrue(result.isPr)
        assertEquals(e1rm(100.0, 5), result.previousBest!!, 1e-9)
    }

    @Test
    fun `logged entry carries today and the set's numbers`() = runTest {
        val result = logSets(sets(100.0, 3), WeightUnit.KG)
        assertEquals(100L, result.entry.day)
        assertEquals(3, result.entry.reps)
        assertEquals(Weights.fromUnits(100.0), result.entry.weight)
    }
}
