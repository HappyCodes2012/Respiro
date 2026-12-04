package com.happy.codes.respiro.feature.plates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.LogStats
import com.happy.codes.respiro.core.domain.SessionSet
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.repository.EntitlementRepository
import com.happy.codes.respiro.core.domain.repository.LogRepository
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.ui.stateInUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlatesUiState(
    val settings: UserSettings = UserSettings(),
    val isPro: Boolean = false,
    /** Best e1RM per lift in the current unit, for loading by % of max. */
    val maxes: Map<Lift, Double> = emptyMap(),
)

@HiltViewModel
class PlatesViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    entitlements: EntitlementRepository,
    log: LogRepository,
) : ViewModel() {

    val uiState: StateFlow<PlatesUiState> = combine(
        settingsRepo.settings.onStart { emit(UserSettings()) },
        entitlements.isPro,
        log.all.onStart { emit(emptyList()) },
    ) { settings, isPro, logged ->
        PlatesUiState(settings, isPro, LogStats.bestByLift(logged, settings.unit))
    }.stateInUi(viewModelScope, PlatesUiState(isPro = entitlements.isPro.value))

    fun setCollars(on: Boolean) = save { setCollars(on) }
    fun setBarWeight(centi: Long) = save { setBarWeight(centi) }
    fun useCustomWarmup(on: Boolean) = save { setUseCustomWarmup(on) }
    fun setSession(sets: List<SessionSet>, index: Int) = save { setSession(sets, index) }
    fun selectSessionSet(index: Int) = save { setSessionIndex(index) }

    private fun save(block: suspend SettingsRepository.() -> Unit) {
        viewModelScope.launch { settingsRepo.block() }
    }
}
