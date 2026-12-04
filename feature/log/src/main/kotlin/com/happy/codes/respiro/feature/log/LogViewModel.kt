package com.happy.codes.respiro.feature.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happy.codes.respiro.core.domain.Federation
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.LogEntry
import com.happy.codes.respiro.core.domain.LogStats
import com.happy.codes.respiro.core.domain.Sex
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.repository.EntitlementRepository
import com.happy.codes.respiro.core.domain.repository.LogRepository
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.ui.stateInUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LogUiState(
    val settings: UserSettings = UserSettings(),
    val isPro: Boolean = false,
    /** Sets of the lift on screen, newest first; null while that lift loads. */
    val entries: List<LogEntry>? = null,
    /** Best e1RM per lift in kg, whatever unit the sets were logged in: scores and meets are kg. */
    val maxesKg: Map<Lift, Double> = emptyMap(),
    val today: Long = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LogViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    entitlements: EntitlementRepository,
    private val log: LogRepository,
) : ViewModel() {

    private val lift = MutableStateFlow<Lift?>(null)

    private val liftEntries = lift.flatMapLatest { l ->
        // A different lift starts from "loading" again rather than showing the previous lift's sets.
        if (l == null) flowOf(null) else log.lift(l).map<List<LogEntry>, List<LogEntry>?> { it }.onStart { emit(null) }
    }

    val uiState: StateFlow<LogUiState> = combine(
        settingsRepo.settings.onStart { emit(UserSettings()) },
        entitlements.isPro,
        liftEntries,
        log.all.onStart { emit(emptyList()) },
    ) { settings, isPro, entries, all ->
        LogUiState(settings, isPro, entries, LogStats.bestByLift(all, WeightUnit.KG), log.today())
    }.stateInUi(viewModelScope, LogUiState(isPro = entitlements.isPro.value, today = log.today()))

    /** The lift chips live above this screen; it follows whichever is selected. */
    fun show(lift: Lift) {
        this.lift.value = lift
    }

    fun setBodyweightKg(centi: Long) = save { setBodyweightKg(centi) }
    fun setSex(sex: Sex) = save { setSex(sex) }
    fun setFederation(federation: Federation) = save { setFederation(federation) }
    fun setMeetAttempts(lift: Lift, attempts: List<Long>?) = save { setMeetAttempts(lift, attempts) }

    private fun save(block: suspend SettingsRepository.() -> Unit) {
        viewModelScope.launch { settingsRepo.block() }
    }
}
