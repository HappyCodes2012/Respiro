package com.happy.codes.respiro.ui.plates

import app.cash.turbine.test
import com.happy.codes.respiro.domain.Lift
import com.happy.codes.respiro.domain.NewSets
import com.happy.codes.respiro.domain.OneRepMax
import com.happy.codes.respiro.domain.UserSettings
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.domain.Weights
import com.happy.codes.respiro.domain.testing.FakeEntitlementRepository
import com.happy.codes.respiro.domain.testing.FakeLogRepository
import com.happy.codes.respiro.domain.testing.FakeSettingsRepository
import com.happy.codes.respiro.ui.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlatesViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val settings = FakeSettingsRepository(UserSettings(unit = WeightUnit.LB))
    private val log = FakeLogRepository()
    // Lazy: viewModelScope must start after the rule installs the test Main dispatcher.
    private val vm by lazy {
        PlatesViewModel(settings, FakeEntitlementRepository(), log)
    }

    @Test
    fun `maxes for percent loading are in the user's unit`() = runTest {
        log.add(NewSets(Lift.SQUAT, Weights.fromUnits(100.0), WeightUnit.KG, 5, 1, null, null))
        vm.uiState.test {
            val lb = Weights.toUnits(Weights.convert(Weights.fromUnits(100.0), WeightUnit.KG, WeightUnit.LB))
            assertEquals(OneRepMax.estimate(lb, 5)!!.average, expectMostRecentItem().maxes[Lift.SQUAT]!!, 1e-6)
        }
    }

    @Test
    fun `collars and session edits are saved`() = runTest {
        vm.setCollars(true)
        vm.selectSessionSet(3)
        assertTrue(settings.current().collars)
        assertEquals(3, settings.current().sessionIndex)
    }
}
