package com.happy.codes.respiro.feature.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happy.codes.respiro.core.domain.LogEntry
import com.happy.codes.respiro.core.domain.TimerState
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.repository.EntitlementRepository
import com.happy.codes.respiro.core.domain.repository.LogRepository
import com.happy.codes.respiro.core.domain.repository.RestTimerController
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.ui.stateInUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

data class TimerUiState(
    val timer: TimerState,
    val settings: UserSettings = UserSettings(),
    val isPro: Boolean = false,
    /** What "Log set" after rest would repeat. */
    val lastSet: LogEntry? = null,
) {
    val presetsSec: List<Int> get() = settings.presetsSec(isPro)
}

@HiltViewModel
class TimerViewModel @Inject constructor(
    private val timer: RestTimerController,
    settings: SettingsRepository,
    entitlements: EntitlementRepository,
    log: LogRepository,
) : ViewModel() {

    val uiState: StateFlow<TimerUiState> = combine(
        timer.state,
        settings.settings.onStart { emit(UserSettings()) },
        entitlements.isPro,
        log.latest.onStart { emit(null) },
        ::TimerUiState,
    ).stateInUi(viewModelScope, TimerUiState(timer.state.value, isPro = entitlements.isPro.value))

    fun start(durationMs: Long? = null) = timer.start(durationMs)
    fun pause() = timer.pause()
    fun resume() = timer.resume()
    fun adjust(deltaMs: Long) = timer.adjust(deltaMs)
    fun reset() = timer.reset()
    fun tick() = timer.tick()
}
