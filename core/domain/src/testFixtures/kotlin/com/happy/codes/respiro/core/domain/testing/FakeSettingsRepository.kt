package com.happy.codes.respiro.core.domain.testing

import com.happy.codes.respiro.core.domain.Federation
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.PlateStock
import com.happy.codes.respiro.core.domain.SavedBar
import com.happy.codes.respiro.core.domain.SessionSet
import com.happy.codes.respiro.core.domain.Sex
import com.happy.codes.respiro.core.domain.TimerState
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.WarmupScheme
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** In-memory settings. Setters store what they are given; the real repository's clamping is tested on its own. */
class FakeSettingsRepository(initial: UserSettings = UserSettings()) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: StateFlow<UserSettings> = state
    var timer: TimerState? = null

    private fun update(block: UserSettings.() -> UserSettings) {
        state.value = state.value.block()
    }

    override suspend fun current(): UserSettings = state.value
    override suspend fun setUnit(unit: WeightUnit) = update { copy(unit = unit) }
    override suspend fun setBarWeight(centi: Long) = update { copy(barWeight = centi) }
    override suspend fun setPlates(plates: List<PlateStock>) = update { copy(plates = plates) }
    override suspend fun resetPlates() = update { copy(plates = UserSettings(unit = unit).plates) }
    override suspend fun setPresets(seconds: List<Int>) = update { copy(customPresetsSec = seconds) }
    override suspend fun setDefaultRest(seconds: Int) = update { copy(defaultRestSec = seconds) }
    override suspend fun setKeepScreenOn(enabled: Boolean) = update { copy(keepScreenOn = enabled) }
    override suspend fun setProCached(isPro: Boolean) = update { copy(proCached = isPro) }
    override suspend fun setCollars(enabled: Boolean) = update { copy(collars = enabled) }
    override suspend fun setCompetitionColors(enabled: Boolean) = update { copy(competitionColors = enabled) }
    override suspend fun setSavedBars(bars: List<SavedBar>) = update { copy(savedBars = bars) }
    override suspend fun setCustomWarmup(scheme: WarmupScheme) = update { copy(customWarmup = scheme, useCustomWarmup = true) }
    override suspend fun setUseCustomWarmup(enabled: Boolean) = update { copy(useCustomWarmup = enabled) }
    override suspend fun setSession(sets: List<SessionSet>, index: Int) = update { copy(session = sets, sessionIndex = index) }
    override suspend fun setSessionIndex(index: Int) = update { copy(sessionIndex = index) }
    override suspend fun setOfferLogAfterRest(enabled: Boolean) = update { copy(offerLogAfterRest = enabled) }
    override suspend fun setBodyweightKg(centi: Long) = update { copy(bodyweightKg = centi) }
    override suspend fun setSex(sex: Sex) = update { copy(sex = sex) }
    override suspend fun setFederation(federation: Federation) = update { copy(federation = federation, meetAttempts = emptyMap()) }
    override suspend fun setMeetAttempts(lift: Lift, attempts: List<Long>?) =
        update { copy(meetAttempts = if (attempts == null) meetAttempts - lift else meetAttempts + (lift to attempts)) }
    override suspend fun addVariation(lift: Lift, name: String) =
        update { copy(customLifts = customLifts + (lift to customLifts[lift].orEmpty() + name)) }
    override suspend fun removeVariation(lift: Lift, name: String) =
        update { copy(customLifts = customLifts + (lift to customLifts[lift].orEmpty() - name)) }
    override suspend fun saveTimer(state: TimerState) {
        timer = state
    }
    override suspend fun loadTimer(): TimerState? = timer
}
