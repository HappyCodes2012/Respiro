package com.happy.codes.respiro.feature.settings

import app.cash.turbine.test
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.repository.LogExporter
import com.happy.codes.respiro.core.domain.testing.FakeEntitlementRepository
import com.happy.codes.respiro.core.domain.testing.FakeSettingsRepository
import com.happy.codes.respiro.core.testing.FakeAdsConsent
import com.happy.codes.respiro.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val entitlements = FakeEntitlementRepository()
    private var exports = 0
    // Lazy: viewModelScope must start after the rule installs the test Main dispatcher.
    private val vm by lazy {
        SettingsViewModel(settings, entitlements, FakeAdsConsent(), object : LogExporter {
            override suspend fun share() {
                exports++
            }
        })
    }

    @Test
    fun `changes show up in the state`() = runTest {
        vm.uiState.test {
            vm.setUnit(WeightUnit.LB)
            assertEquals(WeightUnit.LB, expectMostRecentItem()!!.settings.unit)
            vm.setDebugPro(true)
            assertTrue(expectMostRecentItem()!!.isPro)
        }
    }

    @Test
    fun `restore is a user-initiated refresh and export shares the log`() = runTest {
        vm.restorePurchases()
        vm.exportLog()
        assertEquals(listOf(true), entitlements.refreshes)
        assertEquals(1, exports)
    }
}
