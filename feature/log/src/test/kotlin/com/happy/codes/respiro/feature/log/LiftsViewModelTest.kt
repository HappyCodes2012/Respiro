package com.happy.codes.respiro.feature.log

import app.cash.turbine.test
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.NewSets
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.testing.FakeLogRepository
import com.happy.codes.respiro.core.domain.testing.FakeSettingsRepository
import com.happy.codes.respiro.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LiftsViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val log = FakeLogRepository()
    private val vm by lazy { LiftsViewModel(settings, log) }

    @Test
    fun `variations are added and removed per lift`() = runTest {
        vm.uiState.test {
            vm.add(Lift.SQUAT, "Pause")
            vm.add(Lift.BENCH, "Close grip")
            assertEquals(listOf("Pause"), expectMostRecentItem()!!.variations[Lift.SQUAT])
            vm.remove(Lift.SQUAT, "Pause")
            val state = expectMostRecentItem()!!
            assertEquals(emptyList<String>(), state.variations[Lift.SQUAT])
            assertEquals(listOf("Close grip"), state.variations[Lift.BENCH])
        }
    }

    @Test
    fun `counts sets per lift and variation`() = runTest {
        log.add(NewSets(Lift.SQUAT, 10_000, WeightUnit.KG, 5, 3, null, null, variation = "Pause"))
        log.add(NewSets(Lift.SQUAT, 12_000, WeightUnit.KG, 5, 2, null, null))
        vm.uiState.test {
            val counts = expectMostRecentItem()!!.counts
            assertEquals(3, counts[Lift.SQUAT to "Pause"])
            assertEquals(2, counts[Lift.SQUAT to null])
        }
    }
}
