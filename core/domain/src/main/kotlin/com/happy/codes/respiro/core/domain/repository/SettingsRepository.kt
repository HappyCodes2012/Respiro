package com.happy.codes.respiro.core.domain.repository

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
import kotlinx.coroutines.flow.Flow

/** The user's preferences and Pro setup. Reads never fail: bad or missing values fall back to defaults. */
interface SettingsRepository {
    val settings: Flow<UserSettings>

    suspend fun current(): UserSettings

    /** Switching unit also resets bar, plates and saved bars to that unit's defaults. */
    suspend fun setUnit(unit: WeightUnit)
    suspend fun setBarWeight(centi: Long)
    suspend fun setPlates(plates: List<PlateStock>)
    suspend fun resetPlates()
    suspend fun setPresets(seconds: List<Int>)
    suspend fun setDefaultRest(seconds: Int)
    suspend fun setKeepScreenOn(enabled: Boolean)
    suspend fun setProCached(isPro: Boolean)
    suspend fun setCollars(enabled: Boolean)
    suspend fun setCompetitionColors(enabled: Boolean)
    suspend fun setSavedBars(bars: List<SavedBar>)
    suspend fun setCustomWarmup(scheme: WarmupScheme)
    suspend fun setUseCustomWarmup(enabled: Boolean)
    suspend fun setSession(sets: List<SessionSet>, index: Int)
    suspend fun setSessionIndex(index: Int)
    suspend fun setOfferLogAfterRest(enabled: Boolean)
    suspend fun setBodyweightKg(centi: Long)
    suspend fun setSex(sex: Sex)

    /** Changing federation drops the adjusted meet attempts, which used the old increments. */
    suspend fun setFederation(federation: Federation)
    suspend fun setMeetAttempts(lift: Lift, attempts: List<Long>?)

    /** Adds [name] under [lift] unless that lift already has it (any case). */
    suspend fun addVariation(lift: Lift, name: String)

    /** Removes [name] from the picker; sets already logged with it keep their label. */
    suspend fun removeVariation(lift: Lift, name: String)

    suspend fun saveTimer(state: TimerState)
    suspend fun loadTimer(): TimerState?
}
