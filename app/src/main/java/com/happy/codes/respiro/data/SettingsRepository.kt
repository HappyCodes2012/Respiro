package com.happy.codes.respiro.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.happy.codes.respiro.domain.PlateStock
import com.happy.codes.respiro.domain.TimerState
import com.happy.codes.respiro.domain.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class UserSettings(
    val unit: WeightUnit = WeightUnit.KG,
    val barWeight: Long = Defaults.bar(WeightUnit.KG),
    val plates: List<PlateStock> = Defaults.plates(WeightUnit.KG),
    /** User presets (Pro). Free users always see [Defaults.FREE_PRESETS_SEC]. */
    val customPresetsSec: List<Int> = Defaults.FREE_PRESETS_SEC,
    val defaultRestSec: Int = Defaults.DEFAULT_REST_SEC,
    val keepScreenOn: Boolean = true,
    val proCached: Boolean = false,
) {
    fun presetsSec(isPro: Boolean): List<Int> = if (isPro) customPresetsSec else Defaults.FREE_PRESETS_SEC
    fun platesFor(isPro: Boolean): List<PlateStock> = if (isPro) plates else Defaults.plates(unit)
}

class SettingsRepository(private val store: DataStore<Preferences>) {

    private object Keys {
        val UNIT = stringPreferencesKey("unit")
        val BAR = longPreferencesKey("bar_weight")
        val PLATES = stringPreferencesKey("plates")
        val PRESETS = stringPreferencesKey("presets")
        val DEFAULT_REST = intPreferencesKey("default_rest_sec")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val PRO_CACHED = booleanPreferencesKey("pro_cached")
        val TIMER = stringPreferencesKey("timer")
    }

    val settings: Flow<UserSettings> = store.data.map { p ->
        val unit = p[Keys.UNIT]?.let { runCatching { WeightUnit.valueOf(it) }.getOrNull() } ?: WeightUnit.KG
        UserSettings(
            unit = unit,
            barWeight = p[Keys.BAR] ?: Defaults.bar(unit),
            plates = SettingsCodec.decodePlates(p[Keys.PLATES]) ?: Defaults.plates(unit),
            customPresetsSec = SettingsCodec.decodePresets(p[Keys.PRESETS]) ?: Defaults.FREE_PRESETS_SEC,
            defaultRestSec = p[Keys.DEFAULT_REST] ?: Defaults.DEFAULT_REST_SEC,
            keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: true,
            proCached = p[Keys.PRO_CACHED] ?: false,
        )
    }

    suspend fun current(): UserSettings = settings.first()

    /** Switching unit resets bar and plates: a kg plate set is not a lb plate set. */
    suspend fun setUnit(unit: WeightUnit) {
        store.edit {
            if (it[Keys.UNIT] == unit.name) return@edit
            it[Keys.UNIT] = unit.name
            it[Keys.BAR] = Defaults.bar(unit)
            it[Keys.PLATES] = SettingsCodec.encodePlates(Defaults.plates(unit))
        }
    }

    suspend fun setBarWeight(centi: Long) = store.edit { it[Keys.BAR] = centi }

    suspend fun setPlates(plates: List<PlateStock>) =
        store.edit { it[Keys.PLATES] = SettingsCodec.encodePlates(plates.sortedByDescending { p -> p.weight }) }

    suspend fun resetPlates() = store.edit {
        val unit = it[Keys.UNIT]?.let { u -> runCatching { WeightUnit.valueOf(u) }.getOrNull() } ?: WeightUnit.KG
        it[Keys.PLATES] = SettingsCodec.encodePlates(Defaults.plates(unit))
    }

    suspend fun setPresets(seconds: List<Int>) =
        store.edit { it[Keys.PRESETS] = SettingsCodec.encodePresets(seconds.distinct().sorted().take(Defaults.MAX_PRESETS)) }

    suspend fun setDefaultRest(seconds: Int) = store.edit { it[Keys.DEFAULT_REST] = seconds }

    suspend fun setKeepScreenOn(enabled: Boolean) = store.edit { it[Keys.KEEP_SCREEN_ON] = enabled }

    suspend fun setProCached(isPro: Boolean) = store.edit { it[Keys.PRO_CACHED] = isPro }

    suspend fun saveTimer(state: TimerState) = store.edit { it[Keys.TIMER] = SettingsCodec.encodeTimer(state) }

    suspend fun loadTimer(): TimerState? = SettingsCodec.decodeTimer(store.data.first()[Keys.TIMER])
}
