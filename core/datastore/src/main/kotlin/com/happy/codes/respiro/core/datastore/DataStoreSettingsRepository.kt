package com.happy.codes.respiro.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.happy.codes.respiro.core.domain.Federation
import com.happy.codes.respiro.core.domain.Defaults
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.MAX_VARIATIONS
import com.happy.codes.respiro.core.domain.MAX_VARIATION_NAME
import com.happy.codes.respiro.core.domain.SavedBar
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.domain.PlateStock
import com.happy.codes.respiro.core.domain.Sex
import com.happy.codes.respiro.core.domain.SessionSet
import com.happy.codes.respiro.core.domain.TimerState
import com.happy.codes.respiro.core.domain.WarmupScheme
import com.happy.codes.respiro.core.domain.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** [SettingsRepository] over a Preferences DataStore. Lenient on read: bad values fall back to defaults. */
@Singleton
class DataStoreSettingsRepository @Inject constructor(private val store: DataStore<Preferences>) : SettingsRepository {

    private suspend fun edit(block: suspend (MutablePreferences) -> Unit) {
        store.edit(block)
    }

    private object Keys {
        val UNIT = stringPreferencesKey("unit")
        val BAR = longPreferencesKey("bar_weight")
        val PLATES = stringPreferencesKey("plates")
        val PRESETS = stringPreferencesKey("presets")
        val DEFAULT_REST = intPreferencesKey("default_rest_sec")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val PRO_CACHED = booleanPreferencesKey("pro_cached")
        val TIMER = stringPreferencesKey("timer")
        val COLLARS = booleanPreferencesKey("collars")
        val COMPETITION_COLORS = booleanPreferencesKey("competition_colors")
        val BARS = stringPreferencesKey("saved_bars")
        val WARMUP = stringPreferencesKey("warmup_scheme")
        val USE_CUSTOM_WARMUP = booleanPreferencesKey("use_custom_warmup")
        val SESSION = stringPreferencesKey("session_sets")
        val SESSION_INDEX = intPreferencesKey("session_index")
        val OFFER_LOG_AFTER_REST = booleanPreferencesKey("offer_log_after_rest")
        val BODYWEIGHT_KG = longPreferencesKey("bodyweight_kg")
        val SEX = stringPreferencesKey("sex")
        val FEDERATION = stringPreferencesKey("federation")
        val MEET_ATTEMPTS = stringPreferencesKey("meet_attempts")
        val CUSTOM_LIFTS = stringPreferencesKey("custom_lifts")
    }

    override val settings: Flow<UserSettings> = store.data.map { p ->
        val unit = p[Keys.UNIT]?.let { runCatching { WeightUnit.valueOf(it) }.getOrNull() } ?: WeightUnit.KG
        UserSettings(
            unit = unit,
            barWeight = p[Keys.BAR] ?: Defaults.bar(unit),
            plates = SettingsCodec.decodePlates(p[Keys.PLATES]) ?: Defaults.plates(unit),
            customPresetsSec = SettingsCodec.decodePresets(p[Keys.PRESETS]) ?: Defaults.FREE_PRESETS_SEC,
            defaultRestSec = p[Keys.DEFAULT_REST] ?: Defaults.DEFAULT_REST_SEC,
            keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: true,
            proCached = p[Keys.PRO_CACHED] ?: false,
            collars = p[Keys.COLLARS] ?: false,
            competitionColors = p[Keys.COMPETITION_COLORS] ?: false,
            savedBars = SettingsCodec.decodeBars(p[Keys.BARS]) ?: Defaults.bars(unit),
            customWarmup = SettingsCodec.decodeScheme(p[Keys.WARMUP]),
            useCustomWarmup = p[Keys.USE_CUSTOM_WARMUP] ?: false,
            session = SettingsCodec.decodeSession(p[Keys.SESSION]) ?: emptyList(),
            sessionIndex = p[Keys.SESSION_INDEX] ?: 0,
            offerLogAfterRest = p[Keys.OFFER_LOG_AFTER_REST] ?: false,
            bodyweightKg = p[Keys.BODYWEIGHT_KG]?.takeIf { it > 0 },
            sex = p[Keys.SEX]?.let { runCatching { Sex.valueOf(it) }.getOrNull() },
            federation = p[Keys.FEDERATION]?.let { runCatching { Federation.valueOf(it) }.getOrNull() } ?: Federation.IPF,
            meetAttempts = SettingsCodec.decodeAttempts(p[Keys.MEET_ATTEMPTS]),
            customLifts = SettingsCodec.decodeLifts(p[Keys.CUSTOM_LIFTS]),
        )
    }

    override suspend fun current(): UserSettings = settings.first()

    /** Switching unit resets bar and plates: a kg plate set is not a lb plate set. */
    override suspend fun setUnit(unit: WeightUnit) {
        store.edit {
            if (it[Keys.UNIT] == unit.name) return@edit
            it[Keys.UNIT] = unit.name
            it[Keys.BAR] = Defaults.bar(unit)
            it[Keys.PLATES] = SettingsCodec.encodePlates(Defaults.plates(unit))
            it[Keys.BARS] = SettingsCodec.encodeBars(Defaults.bars(unit))
            it[Keys.SESSION] = ""
            it[Keys.SESSION_INDEX] = 0
        }
    }

    override suspend fun setBarWeight(centi: Long) = edit { it[Keys.BAR] = centi }

    override suspend fun setPlates(plates: List<PlateStock>) =
        edit { it[Keys.PLATES] = SettingsCodec.encodePlates(plates.sortedByDescending { p -> p.weight }) }

    override suspend fun resetPlates() = edit {
        val unit = it[Keys.UNIT]?.let { u -> runCatching { WeightUnit.valueOf(u) }.getOrNull() } ?: WeightUnit.KG
        it[Keys.PLATES] = SettingsCodec.encodePlates(Defaults.plates(unit))
    }

    override suspend fun setPresets(seconds: List<Int>) =
        edit { it[Keys.PRESETS] = SettingsCodec.encodePresets(seconds.distinct().sorted().take(Defaults.MAX_PRESETS)) }

    override suspend fun setDefaultRest(seconds: Int) = edit { it[Keys.DEFAULT_REST] = seconds }

    override suspend fun setKeepScreenOn(enabled: Boolean) = edit { it[Keys.KEEP_SCREEN_ON] = enabled }

    override suspend fun setProCached(isPro: Boolean) = edit { it[Keys.PRO_CACHED] = isPro }

    override suspend fun setCollars(enabled: Boolean) = edit { it[Keys.COLLARS] = enabled }

    override suspend fun setCompetitionColors(enabled: Boolean) = edit { it[Keys.COMPETITION_COLORS] = enabled }

    override suspend fun setSavedBars(bars: List<SavedBar>) =
        edit { it[Keys.BARS] = SettingsCodec.encodeBars(bars.take(Defaults.MAX_BARS)) }

    override suspend fun setCustomWarmup(scheme: WarmupScheme) = edit {
        it[Keys.WARMUP] = SettingsCodec.encodeScheme(scheme)
        it[Keys.USE_CUSTOM_WARMUP] = true
    }

    override suspend fun setUseCustomWarmup(enabled: Boolean) = edit { it[Keys.USE_CUSTOM_WARMUP] = enabled }

    override suspend fun setSession(sets: List<SessionSet>, index: Int) = edit {
        val kept = sets.take(Defaults.MAX_SESSION_SETS)
        it[Keys.SESSION] = SettingsCodec.encodeSession(kept)
        it[Keys.SESSION_INDEX] = index.coerceIn(0, (kept.size - 1).coerceAtLeast(0))
    }

    override suspend fun setSessionIndex(index: Int) = edit { it[Keys.SESSION_INDEX] = index.coerceAtLeast(0) }

    override suspend fun setOfferLogAfterRest(enabled: Boolean) = edit { it[Keys.OFFER_LOG_AFTER_REST] = enabled }

    override suspend fun setBodyweightKg(centi: Long) = edit { it[Keys.BODYWEIGHT_KG] = centi }

    override suspend fun setSex(sex: Sex) = edit { it[Keys.SEX] = sex.name }

    /** A new federation means new increments: adjusted attempts start over. */
    override suspend fun setFederation(federation: Federation) = edit {
        it[Keys.FEDERATION] = federation.name
        it.remove(Keys.MEET_ATTEMPTS)
    }

    override suspend fun setMeetAttempts(lift: Lift, attempts: List<Long>?) = edit {
        val all = SettingsCodec.decodeAttempts(it[Keys.MEET_ATTEMPTS]).toMutableMap()
        if (attempts == null) all.remove(lift) else all[lift] = attempts
        it[Keys.MEET_ATTEMPTS] = SettingsCodec.encodeAttempts(all)
    }

    /** Adds [name] under [lift] unless that lift already has it (any case). */
    override suspend fun addVariation(lift: Lift, name: String) = edit {
        val clean = name.trim().take(MAX_VARIATION_NAME)
        if (clean.isEmpty()) return@edit
        val all = SettingsCodec.decodeLifts(it[Keys.CUSTOM_LIFTS]).toMutableMap()
        val list = all[lift].orEmpty()
        if (list.any { v -> v.equals(clean, ignoreCase = true) } || list.size >= MAX_VARIATIONS) return@edit
        all[lift] = list + clean
        it[Keys.CUSTOM_LIFTS] = SettingsCodec.encodeLifts(all)
    }

    /** Removes [name] from the picker; sets already logged with it keep their label. */
    override suspend fun removeVariation(lift: Lift, name: String) = edit {
        val all = SettingsCodec.decodeLifts(it[Keys.CUSTOM_LIFTS]).toMutableMap()
        all[lift] = all[lift].orEmpty() - name
        it[Keys.CUSTOM_LIFTS] = SettingsCodec.encodeLifts(all)
    }

    override suspend fun saveTimer(state: TimerState) = edit { it[Keys.TIMER] = SettingsCodec.encodeTimer(state) }

    override suspend fun loadTimer(): TimerState? = SettingsCodec.decodeTimer(store.data.first()[Keys.TIMER])
}
