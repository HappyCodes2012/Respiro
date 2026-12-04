package com.happy.codes.respiro.feature.paywall

import android.app.Activity
import com.happy.codes.respiro.core.domain.testing.FakeEntitlementRepository
import com.happy.codes.respiro.core.common.platform.PurchaseLauncher
import com.happy.codes.respiro.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PaywallViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val entitlements = FakeEntitlementRepository()
    // Lazy: viewModelScope must start after the rule installs the test Main dispatcher.
    private val vm by lazy {
        PaywallViewModel(entitlements, object : PurchaseLauncher {
            override fun launchPurchase(activity: Activity) = Unit
        })
    }

    @Test
    fun `opening refreshes quietly and restore asks loudly`() = runTest {
        vm.restore()
        assertEquals(listOf(false, true), entitlements.refreshes)
    }
}
