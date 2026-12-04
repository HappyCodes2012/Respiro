package com.happy.codes.respiro.feature.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.repository.LogRepository
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.ui.stateInUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LiftsUiState(
    val variations: Map<Lift, List<String>>,
    /** Logged sets per lift and variation (null = the competition lift). */
    val counts: Map<Pair<Lift, String?>, Int>,
)

@HiltViewModel
class LiftsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    log: LogRepository,
) : ViewModel() {

    /** Null until settings load; counts fill in when the log does. */
    val uiState: StateFlow<LiftsUiState?> =
        combine(settingsRepo.settings, log.all.onStart { emit(emptyList()) }) { settings, logged ->
            LiftsUiState(settings.customLifts, logged.groupingBy { it.lift to it.variation }.eachCount())
        }.stateInUi(viewModelScope, null)

    fun add(lift: Lift, name: String) {
        viewModelScope.launch { settingsRepo.addVariation(lift, name) }
    }

    fun remove(lift: Lift, name: String) {
        viewModelScope.launch { settingsRepo.removeVariation(lift, name) }
    }
}
