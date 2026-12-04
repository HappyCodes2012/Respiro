package com.happy.codes.respiro.feature.settings

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happy.codes.respiro.core.domain.PlateStock
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.repository.EntitlementRepository
import com.happy.codes.respiro.core.domain.repository.LogExporter
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.common.platform.AdsConsent
import com.happy.codes.respiro.core.ui.stateInUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: UserSettings,
    val isPro: Boolean,
    val debugPro: Boolean,
    /** The ad consent form asks for a way back to it (GDPR regions). */
    val privacyOptionsRequired: Boolean,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val entitlements: EntitlementRepository,
    private val ads: AdsConsent,
    private val exporter: LogExporter,
) : ViewModel() {

    /** Null until settings load, so toggles never flash their defaults. */
    val uiState: StateFlow<SettingsUiState?> = combine(
        settingsRepo.settings,
        entitlements.isPro,
        entitlements.debugPro,
        ads.privacyOptionsRequired,
        ::SettingsUiState,
    ).stateInUi(viewModelScope, null)

    fun setUnit(unit: WeightUnit) = save { setUnit(unit) }
    fun setBarWeight(centi: Long) = save { setBarWeight(centi) }
    fun setKeepScreenOn(on: Boolean) = save { setKeepScreenOn(on) }
    fun setPresets(seconds: List<Int>) = save { setPresets(seconds) }
    fun setPlates(plates: List<PlateStock>) = save { setPlates(plates) }
    fun resetPlates() = save { resetPlates() }
    fun setCollars(on: Boolean) = save { setCollars(on) }
    fun setCompetitionColors(on: Boolean) = save { setCompetitionColors(on) }
    fun setOfferLogAfterRest(on: Boolean) = save { setOfferLogAfterRest(on) }

    fun exportLog() {
        viewModelScope.launch { exporter.share() }
    }

    fun restorePurchases() {
        viewModelScope.launch { entitlements.refresh(userInitiated = true) }
    }

    fun setDebugPro(on: Boolean) = entitlements.setDebugPro(on)

    fun showPrivacyOptions(activity: Activity) = ads.showPrivacyOptions(activity)

    private fun save(block: suspend SettingsRepository.() -> Unit) {
        viewModelScope.launch { settingsRepo.block() }
    }
}
