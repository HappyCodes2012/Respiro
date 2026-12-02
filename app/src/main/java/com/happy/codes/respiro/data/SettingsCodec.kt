package com.happy.codes.respiro.data

import com.happy.codes.respiro.domain.PlateStock
import com.happy.codes.respiro.domain.TimerState
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.domain.Weights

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
}

/** String encodings for values stored in DataStore preferences. Lenient on read: bad data -> null. */
object SettingsCodec {

    fun encodePlates(plates: List<PlateStock>): String =
        plates.joinToString(",") { "${it.weight}:${it.pairs}" }

    fun decodePlates(raw: String?): List<PlateStock>? {
        if (raw == null) return null
        if (raw.isEmpty()) return emptyList()
        return raw.split(",").map { entry ->
            val parts = entry.split(":")
            if (parts.size != 2) return null
            val w = parts[0].toLongOrNull() ?: return null
            val p = parts[1].toIntOrNull() ?: return null
            if (w <= 0 || p < 0) return null
            PlateStock(w, p)
        }
    }

    fun encodePresets(seconds: List<Int>): String = seconds.joinToString(",")

    fun decodePresets(raw: String?): List<Int>? {
        if (raw.isNullOrEmpty()) return null
        return raw.split(",").map { it.toIntOrNull()?.takeIf { s -> s > 0 } ?: return null }
    }

    fun encodeTimer(state: TimerState): String = when (state) {
        is TimerState.Idle -> "I|${state.durationMs}|0"
        is TimerState.Running -> "R|${state.durationMs}|${state.endAtMs}"
        is TimerState.Paused -> "P|${state.durationMs}|${state.remainingMs}"
        is TimerState.Finished -> "F|${state.durationMs}|${state.finishedAtMs}"
    }

    fun decodeTimer(raw: String?): TimerState? {
        val parts = raw?.split("|") ?: return null
        if (parts.size != 3) return null
        val duration = parts[1].toLongOrNull() ?: return null
        val value = parts[2].toLongOrNull() ?: return null
        return when (parts[0]) {
            "I" -> TimerState.Idle(duration)
            "R" -> TimerState.Running(duration, value)
            "P" -> TimerState.Paused(duration, value)
            "F" -> TimerState.Finished(duration, value)
            else -> null
        }
    }
}
