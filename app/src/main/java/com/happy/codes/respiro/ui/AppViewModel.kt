package com.happy.codes.respiro.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happy.codes.respiro.core.domain.BillingMessage
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.LogEntry
import com.happy.codes.respiro.core.domain.NewSets
import com.happy.codes.respiro.core.domain.TimerState
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.repository.EntitlementRepository
import com.happy.codes.respiro.core.domain.repository.LogRepository
import com.happy.codes.respiro.core.domain.repository.RestTimerController
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.domain.usecase.LogSetsUseCase
import com.happy.codes.respiro.core.domain.usecase.LoggedSets
import com.happy.codes.respiro.core.common.platform.AdsConsent
import com.happy.codes.respiro.core.ui.stateInUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppUiState(
    val settings: UserSettings = UserSettings(),
    val isPro: Boolean = false,
    /** Drives the lime "Rest over" takeover of the whole app. */
    val timer: TimerState = TimerState.Idle(0),
    val billingMessage: BillingMessage? = null,
    /** Banner only for Free users who gave (or didn't need) ad consent. */
    val showBanner: Boolean = false,
)

/** Things the shell reacts to once: snackbars and the PR moment. */
sealed interface AppEvent {
    data class Logged(val lift: Lift, val sets: Int, val result: LoggedSets) : AppEvent
    data class Repeated(val lift: Lift) : AppEvent
    data class Deleted(val entry: LogEntry) : AppEvent
}

/** The app shell: what every tab shares (log sheet, snackbars, takeover, banner). */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val entitlements: EntitlementRepository,
    timer: RestTimerController,
    ads: AdsConsent,
    private val log: LogRepository,
    private val logSets: LogSetsUseCase,
) : ViewModel() {

    val uiState: StateFlow<AppUiState> = combine(
        settings.settings.onStart { emit(UserSettings()) },
        entitlements.isPro,
        timer.state,
        entitlements.message,
        ads.canRequestAds,
    ) { s, isPro, timerState, message, canRequestAds ->
        AppUiState(s, isPro, timerState, message, showBanner = !isPro && canRequestAds)
    }.stateInUi(viewModelScope, AppUiState(isPro = entitlements.isPro.value, timer = timer.state.value))

    private val _events = Channel<AppEvent>(Channel.BUFFERED)
    val events: Flow<AppEvent> = _events.receiveAsFlow()

    fun consumeBillingMessage() = entitlements.consumeMessage()

    fun log(new: NewSets) {
        viewModelScope.launch {
            val result = logSets(new, settings.current().unit)
            _events.send(AppEvent.Logged(new.lift, new.sets, result))
        }
    }

    /** "Log set" after rest: one more set exactly like the last one. */
    fun repeat(last: LogEntry) {
        viewModelScope.launch {
            log.repeat(last)
            _events.send(AppEvent.Repeated(last.lift))
        }
    }

    fun update(entry: LogEntry) {
        viewModelScope.launch { log.update(entry) }
    }

    fun delete(entry: LogEntry) {
        viewModelScope.launch {
            log.delete(entry.id)
            _events.send(AppEvent.Deleted(entry))
        }
    }

    fun undoDelete(entry: LogEntry) {
        viewModelScope.launch { log.restore(entry) }
    }

    /** For the sheet's "same as last time". */
    suspend fun lastSet(lift: Lift): LogEntry? = log.last(lift)
}
