package com.happy.codes.respiro.feature.timer

import app.cash.turbine.test
import com.happy.codes.respiro.core.domain.Defaults
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.NewSets
import com.happy.codes.respiro.core.domain.TimerState
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.testing.FakeEntitlementRepository
import com.happy.codes.respiro.core.domain.testing.FakeLogRepository
import com.happy.codes.respiro.core.domain.testing.FakeRestTimerController
import com.happy.codes.respiro.core.domain.testing.FakeSettingsRepository
import com.happy.codes.respiro.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TimerViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val timer = FakeRestTimerController(now = 0)
    private val settings = FakeSettingsRepository(UserSettings(customPresetsSec = listOf(45, 75)))
    private val entitlements = FakeEntitlementRepository()
    private val log = FakeLogRepository()

    // Lazy: viewModelScope must start after the rule installs the test Main dispatcher.
    private val vm by lazy { TimerViewModel(timer, settings, entitlements, log) }

    @Test
    fun `controls drive the timer`() = runTest {
        vm.uiState.test {
            vm.start(60_000)
            assertEquals(TimerState.Running(60_000, 60_000), expectMostRecentItem().timer)
            timer.now = 20_000
            vm.pause()
            assertEquals(TimerState.Paused(60_000, 40_000), expectMostRecentItem().timer)
            vm.reset()
            assertTrue(expectMostRecentItem().timer is TimerState.Idle)
        }
    }

    @Test
    fun `Free sees the built-in presets, Pro their own`() = runTest {
        vm.uiState.test {
            assertEquals(Defaults.FREE_PRESETS_SEC, expectMostRecentItem().presetsSec)
            entitlements.isPro.value = true
            assertEquals(listOf(45, 75), expectMostRecentItem().presetsSec)
        }
    }

    @Test
    fun `last logged set is offered after rest`() = runTest {
        log.add(NewSets(Lift.BENCH, 8_000, WeightUnit.KG, 5, 1, null, null))
        vm.uiState.test {
            assertEquals(Lift.BENCH, expectMostRecentItem().lastSet?.lift)
        }
    }
}
