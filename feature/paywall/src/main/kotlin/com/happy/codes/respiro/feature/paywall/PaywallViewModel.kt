package com.happy.codes.respiro.feature.paywall

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happy.codes.respiro.core.domain.repository.EntitlementRepository
import com.happy.codes.respiro.core.common.platform.PurchaseLauncher
import com.happy.codes.respiro.core.ui.stateInUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PaywallUiState(val isPro: Boolean = false, val price: String? = null)

@HiltViewModel
class PaywallViewModel @Inject constructor(
    private val entitlements: EntitlementRepository,
    private val purchases: PurchaseLauncher,
) : ViewModel() {

    val uiState: StateFlow<PaywallUiState> = combine(entitlements.isPro, entitlements.price, ::PaywallUiState)
        .stateInUi(viewModelScope, PaywallUiState(entitlements.isPro.value, entitlements.price.value))

    init {
        // Fresh price and ownership every time the paywall opens.
        viewModelScope.launch { entitlements.refresh() }
    }

    fun buy(activity: Activity) = purchases.launchPurchase(activity)

    fun restore() {
        viewModelScope.launch { entitlements.refresh(userInitiated = true) }
    }
}
