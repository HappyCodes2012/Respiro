package com.happy.codes.respiro.core.domain

/** Factory defaults. Weights are centi-units of the given [WeightUnit]. */
object Defaults {
    const val DEFAULT_REST_SEC = 90
    val FREE_PRESETS_SEC = listOf(60, 90, 120, 180)
    const val MAX_PRESETS = 8

    fun bar(unit: WeightUnit): Long = when (unit) {
        WeightUnit.KG -> Weights.fromUnits(20.0)
        WeightUnit.LB -> Weights.fromUnits(45.0)
    }

    fun plates(unit: WeightUnit): List<PlateStock> = when (unit) {
        WeightUnit.KG -> listOf(25.0 to 4, 20.0 to 2, 15.0 to 2, 10.0 to 2, 5.0 to 2, 2.5 to 2, 1.25 to 2)
        WeightUnit.LB -> listOf(45.0 to 4, 35.0 to 2, 25.0 to 2, 10.0 to 2, 5.0 to 2, 2.5 to 2)
    }.map { (w, pairs) -> PlateStock(Weights.fromUnits(w), pairs) }

    /** Both competition collars together (2.5 kg each; 5.5 lb each in a lb gym). */
    fun collarPair(unit: WeightUnit): Long = when (unit) {
        WeightUnit.KG -> Weights.fromUnits(5.0)
        WeightUnit.LB -> Weights.fromUnits(11.0)
    }

    /** Built-in bars. Names starting with [SavedBar.BUILT_IN] are translated in the UI. */
    fun bars(unit: WeightUnit): List<SavedBar> = when (unit) {
        WeightUnit.KG -> listOf("olympic" to 20.0, "womens" to 15.0, "ssb" to 25.0, "trap" to 25.0)
        WeightUnit.LB -> listOf("olympic" to 45.0, "womens" to 35.0, "ssb" to 65.0, "trap" to 55.0)
    }.map { (key, w) -> SavedBar(SavedBar.BUILT_IN + key, Weights.fromUnits(w)) }

    const val MAX_BARS = 12
    const val MAX_SESSION_SETS = 20
}

/** A bar the user owns. [name] is either free text or [BUILT_IN] + a key such as "olympic". */
data class SavedBar(val name: String, val weight: Long) {
    val builtInKey: String? get() = if (name.startsWith(BUILT_IN)) name.removePrefix(BUILT_IN) else null

    companion object {
        const val BUILT_IN = "@"
    }
}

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
