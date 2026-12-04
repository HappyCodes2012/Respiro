package com.happy.codes.respiro.ui.onerm

import app.cash.turbine.test
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.domain.testing.FakeSettingsRepository
import com.happy.codes.respiro.ui.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class OneRmViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val vm by lazy { OneRmViewModel(settings) }

    @Test
    fun `follows the unit setting`() = runTest {
        vm.unit.test {
            assertEquals(WeightUnit.KG, expectMostRecentItem())
            settings.setUnit(WeightUnit.LB)
            assertEquals(WeightUnit.LB, awaitItem())
        }
    }
}
