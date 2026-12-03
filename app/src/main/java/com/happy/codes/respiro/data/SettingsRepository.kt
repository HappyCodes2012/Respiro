package com.happy.codes.respiro.data

import javax.inject.Inject
import javax.inject.Singleton

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.happy.codes.respiro.domain.Federation
import com.happy.codes.respiro.domain.Lift
import com.happy.codes.respiro.domain.PlateStock
import com.happy.codes.respiro.domain.Sex
import com.happy.codes.respiro.domain.SessionSet
import com.happy.codes.respiro.domain.TimerState
import com.happy.codes.respiro.domain.WarmupScheme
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
    /** Competition collars on the bar (free). */
    val collars: Boolean = false,
    /** IPF competition palette for the barbell drawing (Pro). */
    val competitionColors: Boolean = false,
    /** Bars to switch between (Pro). [barWeight] stays the bar in use. */
    val savedBars: List<SavedBar> = Defaults.bars(WeightUnit.KG),
    /** The user's own warm-up scheme (Pro); null until they save one. */
    val customWarmup: WarmupScheme? = null,
    val useCustomWarmup: Boolean = false,
    /** Session plan (Pro): the sets in order and the one being loaded now. */
    val session: List<SessionSet> = emptyList(),
    val sessionIndex: Int = 0,
    /** Show a one-tap "Log set" button when rest is over (free, off by default). */
    val offerLogAfterRest: Boolean = false,
    /** For scores (Pro): bodyweight in centi-kg and sex; null until entered. */
    val bodyweightKg: Long? = null,
    val sex: Sex? = null,
    /** Meet planner (Pro): federation and the attempts the user adjusted (centi-kg, per lift). */
    val federation: Federation = Federation.IPF,
    val meetAttempts: Map<Lift, List<Long>> = emptyMap(),
    /** Pro custom lifts: variations under each competition lift, in the user's order. */
    val customLifts: Map<Lift, List<String>> = emptyMap(),
) {
    /** Variations offered when logging; Free keeps their logged sets but can't pick new ones. */
    fun variationsFor(isPro: Boolean, lift: Lift): List<String> = if (isPro) customLifts[lift].orEmpty() else emptyList()

    fun presetsSec(isPro: Boolean): List<Int> = if (isPro) customPresetsSec else Defaults.FREE_PRESETS_SEC
    fun platesFor(isPro: Boolean): List<PlateStock> = if (isPro) plates else Defaults.plates(unit)

    /** What the bar weighs before plates: the bar plus collars when they are on. */
    val loadedBar: Long get() = barWeight + if (collars) Defaults.collarPair(unit) else 0L

    fun competitionColorsFor(isPro: Boolean): Boolean = isPro && competitionColors

    fun warmupFor(isPro: Boolean): WarmupScheme =
        customWarmup?.takeIf { isPro && useCustomWarmup } ?: WarmupScheme.STANDARD
}

const val MAX_VARIATIONS = 12
const val MAX_VARIATION_NAME = 32

@Singleton
class SettingsRepository @Inject constructor(private val store: DataStore<Preferences>) {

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

    suspend fun current(): UserSettings = settings.first()

    /** Switching unit resets bar and plates: a kg plate set is not a lb plate set. */
    suspend fun setUnit(unit: WeightUnit) {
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

    suspend fun setCollars(enabled: Boolean) = store.edit { it[Keys.COLLARS] = enabled }

    suspend fun setCompetitionColors(enabled: Boolean) = store.edit { it[Keys.COMPETITION_COLORS] = enabled }

    suspend fun setSavedBars(bars: List<SavedBar>) =
        store.edit { it[Keys.BARS] = SettingsCodec.encodeBars(bars.take(Defaults.MAX_BARS)) }

    suspend fun setCustomWarmup(scheme: WarmupScheme) = store.edit {
        it[Keys.WARMUP] = SettingsCodec.encodeScheme(scheme)
        it[Keys.USE_CUSTOM_WARMUP] = true
    }

    suspend fun setUseCustomWarmup(enabled: Boolean) = store.edit { it[Keys.USE_CUSTOM_WARMUP] = enabled }

    suspend fun setSession(sets: List<SessionSet>, index: Int) = store.edit {
        val kept = sets.take(Defaults.MAX_SESSION_SETS)
        it[Keys.SESSION] = SettingsCodec.encodeSession(kept)
        it[Keys.SESSION_INDEX] = index.coerceIn(0, (kept.size - 1).coerceAtLeast(0))
    }

    suspend fun setSessionIndex(index: Int) = store.edit { it[Keys.SESSION_INDEX] = index.coerceAtLeast(0) }

    suspend fun setOfferLogAfterRest(enabled: Boolean) = store.edit { it[Keys.OFFER_LOG_AFTER_REST] = enabled }

    suspend fun setBodyweightKg(centi: Long) = store.edit { it[Keys.BODYWEIGHT_KG] = centi }

    suspend fun setSex(sex: Sex) = store.edit { it[Keys.SEX] = sex.name }

    /** A new federation means new increments: adjusted attempts start over. */
    suspend fun setFederation(federation: Federation) = store.edit {
        it[Keys.FEDERATION] = federation.name
        it.remove(Keys.MEET_ATTEMPTS)
    }

    suspend fun setMeetAttempts(lift: Lift, attempts: List<Long>?) = store.edit {
        val all = SettingsCodec.decodeAttempts(it[Keys.MEET_ATTEMPTS]).toMutableMap()
        if (attempts == null) all.remove(lift) else all[lift] = attempts
        it[Keys.MEET_ATTEMPTS] = SettingsCodec.encodeAttempts(all)
    }

    /** Adds [name] under [lift] unless that lift already has it (any case). */
    suspend fun addVariation(lift: Lift, name: String) = store.edit {
        val clean = name.trim().take(MAX_VARIATION_NAME)
        if (clean.isEmpty()) return@edit
        val all = SettingsCodec.decodeLifts(it[Keys.CUSTOM_LIFTS]).toMutableMap()
        val list = all[lift].orEmpty()
        if (list.any { v -> v.equals(clean, ignoreCase = true) } || list.size >= MAX_VARIATIONS) return@edit
        all[lift] = list + clean
        it[Keys.CUSTOM_LIFTS] = SettingsCodec.encodeLifts(all)
    }

    /** Removes [name] from the picker; sets already logged with it keep their label. */
    suspend fun removeVariation(lift: Lift, name: String) = store.edit {
        val all = SettingsCodec.decodeLifts(it[Keys.CUSTOM_LIFTS]).toMutableMap()
        all[lift] = all[lift].orEmpty() - name
        it[Keys.CUSTOM_LIFTS] = SettingsCodec.encodeLifts(all)
    }

    suspend fun saveTimer(state: TimerState) = store.edit { it[Keys.TIMER] = SettingsCodec.encodeTimer(state) }

    suspend fun loadTimer(): TimerState? = SettingsCodec.decodeTimer(store.data.first()[Keys.TIMER])
}
