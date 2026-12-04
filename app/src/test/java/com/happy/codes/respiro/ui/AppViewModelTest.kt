package com.happy.codes.respiro.ui

import app.cash.turbine.test
import com.happy.codes.respiro.core.domain.BillingMessage
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.NewSets
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.Weights
import com.happy.codes.respiro.core.domain.testing.FakeEntitlementRepository
import com.happy.codes.respiro.core.domain.testing.FakeLogRepository
import com.happy.codes.respiro.core.domain.testing.FakeRestTimerController
import com.happy.codes.respiro.core.domain.testing.FakeSettingsRepository
import com.happy.codes.respiro.core.domain.usecase.LogSetsUseCase
import com.happy.codes.respiro.core.testing.FakeAdsConsent
import com.happy.codes.respiro.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AppViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val entitlements = FakeEntitlementRepository()
    private val ads = FakeAdsConsent()
    private val log = FakeLogRepository()
    // Lazy: viewModelScope must start after the rule installs the test Main dispatcher.
    private val vm by lazy {
        AppViewModel(settings, entitlements, FakeRestTimerController(), ads, log, LogSetsUseCase(log))
    }

    private fun squat(kg: Double, reps: Int = 5, sets: Int = 1) =
        NewSets(Lift.SQUAT, Weights.fromUnits(kg), WeightUnit.KG, reps, sets, null, null)

    @Test
    fun `logging a heavier set reports a PR`() = runTest {
        vm.events.test {
            vm.log(squat(100.0))
            awaitItem() // first set of the lift
            vm.log(squat(110.0, sets = 2))
            val logged = awaitItem() as AppEvent.Logged
            assertTrue(logged.result.isPr)
            assertEquals(2, logged.sets)
            assertEquals(2, logged.result.ids.size)
        }
    }

    @Test
    fun `delete reports the entry and undo puts it back`() = runTest {
        vm.log(squat(100.0))
        val entry = log.all.first().single()
        vm.events.test {
            skipItems(1) // the Logged event above
            vm.delete(entry)
            assertEquals(entry, (awaitItem() as AppEvent.Deleted).entry)
        }
        assertTrue(log.all.first().isEmpty())
        vm.undoDelete(entry)
        assertEquals(1, log.all.first().size)
    }

    @Test
    fun `repeat logs the same set again`() = runTest {
        vm.log(squat(100.0))
        val last = log.all.first().single()
        vm.events.test {
            skipItems(1)
            vm.repeat(last)
            assertEquals(Lift.SQUAT, (awaitItem() as AppEvent.Repeated).lift)
        }
        assertEquals(2, log.all.first().size)
    }

    @Test
    fun `banner only for Free users with ad consent`() = runTest {
        vm.uiState.test {
            assertTrue(expectMostRecentItem().showBanner)
            entitlements.isPro.value = true
            assertFalse(awaitItem().showBanner)
            entitlements.isPro.value = false
            ads.canRequestAds.value = false
            assertFalse(expectMostRecentItem().showBanner)
        }
    }

    @Test
    fun `billing message is shown once`() = runTest {
        vm.uiState.test {
            entitlements.message.value = BillingMessage.THANKS
            assertEquals(BillingMessage.THANKS, expectMostRecentItem().billingMessage)
            vm.consumeBillingMessage()
            assertNull(awaitItem().billingMessage)
        }
    }
}
