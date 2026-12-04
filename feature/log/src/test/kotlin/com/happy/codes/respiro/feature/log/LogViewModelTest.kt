package com.happy.codes.respiro.feature.log

import app.cash.turbine.test
import com.happy.codes.respiro.core.domain.Federation
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.NewSets
import com.happy.codes.respiro.core.domain.OneRepMax
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.Weights
import com.happy.codes.respiro.core.domain.testing.FakeEntitlementRepository
import com.happy.codes.respiro.core.domain.testing.FakeLogRepository
import com.happy.codes.respiro.core.domain.testing.FakeSettingsRepository
import com.happy.codes.respiro.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class LogViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val log = FakeLogRepository(day = 42)
    // Lazy: viewModelScope must start after the rule installs the test Main dispatcher.
    private val vm by lazy {
        LogViewModel(settings, FakeEntitlementRepository(), log)
    }

    @Test
    fun `shows the selected lift's sets`() = runTest {
        log.add(NewSets(Lift.SQUAT, Weights.fromUnits(100.0), WeightUnit.KG, 5, 2, null, null))
        log.add(NewSets(Lift.BENCH, Weights.fromUnits(80.0), WeightUnit.KG, 5, 1, null, null))
        vm.uiState.test {
            assertNull(expectMostRecentItem().entries)
            vm.show(Lift.SQUAT)
            assertEquals(2, expectMostRecentItem().entries!!.size)
            vm.show(Lift.BENCH)
            assertEquals(listOf(Lift.BENCH), expectMostRecentItem().entries!!.map { it.lift })
        }
    }

    @Test
    fun `maxes are in kilograms whatever the log unit`() = runTest {
        log.add(NewSets(Lift.DEADLIFT, Weights.fromUnits(405.0), WeightUnit.LB, 3, 1, null, null))
        vm.uiState.test {
            val kg = Weights.toUnits(Weights.convert(Weights.fromUnits(405.0), WeightUnit.LB, WeightUnit.KG))
            val state = expectMostRecentItem()
            assertEquals(OneRepMax.estimate(kg, 3)!!.average, state.maxesKg[Lift.DEADLIFT]!!, 1e-6)
            assertEquals(42L, state.today)
        }
    }

    @Test
    fun `settings changes go to the repository`() = runTest {
        vm.setFederation(Federation.USAPL)
        vm.setBodyweightKg(8_000)
        assertEquals(Federation.USAPL, settings.current().federation)
        assertEquals(8_000L, settings.current().bodyweightKg)
    }
}
