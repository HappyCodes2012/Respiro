package com.happy.codes.respiro.data

import com.happy.codes.respiro.domain.Lift
import com.happy.codes.respiro.domain.PlateStock
import com.happy.codes.respiro.domain.SavedBar
import com.happy.codes.respiro.domain.SessionSet
import com.happy.codes.respiro.domain.TimerState
import com.happy.codes.respiro.domain.WarmupScheme
import com.happy.codes.respiro.domain.WarmupStep
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.domain.Weights
import java.net.URLDecoder
import java.net.URLEncoder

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

    fun encodeBars(bars: List<SavedBar>): String =
        bars.joinToString(",") { "${URLEncoder.encode(it.name, UTF8)}:${it.weight}" }

    fun decodeBars(raw: String?): List<SavedBar>? {
        if (raw == null) return null
        if (raw.isEmpty()) return emptyList()
        return raw.split(",").map { entry ->
            val parts = entry.split(":")
            if (parts.size != 2) return null
            val name = runCatching { URLDecoder.decode(parts[0], UTF8) }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
            val w = parts[1].toLongOrNull()?.takeIf { it > 0 } ?: return null
            SavedBar(name, w)
        }
    }

    /** "name|B:10,40:5,…": B is the empty bar, otherwise percent:reps. */
    fun encodeScheme(scheme: WarmupScheme): String =
        URLEncoder.encode(scheme.name, UTF8) + "|" +
            scheme.steps.joinToString(",") { "${it.percent ?: "B"}:${it.reps}" }

    fun decodeScheme(raw: String?): WarmupScheme? {
        val (name, body) = raw?.split("|")?.takeIf { it.size == 2 } ?: return null
        if (body.isEmpty()) return null
        val steps = body.split(",").map { entry ->
            val parts = entry.split(":")
            if (parts.size != 2) return null
            val reps = parts[1].toIntOrNull()?.takeIf { it in 1..99 } ?: return null
            val percent = if (parts[0] == "B") null else parts[0].toIntOrNull()?.takeIf { it in 1..100 } ?: return null
            WarmupStep(percent, reps)
        }
        val decoded = runCatching { URLDecoder.decode(name, UTF8) }.getOrNull() ?: return null
        return WarmupScheme(decoded, steps.take(WarmupScheme.MAX_STEPS))
    }

    fun encodeSession(sets: List<SessionSet>): String = sets.joinToString(",") { "${it.weight}:${it.reps}" }

    fun decodeSession(raw: String?): List<SessionSet>? {
        if (raw == null) return null
        if (raw.isEmpty()) return emptyList()
        return raw.split(",").map { entry ->
            val parts = entry.split(":")
            if (parts.size != 2) return null
            val w = parts[0].toLongOrNull()?.takeIf { it > 0 } ?: return null
            val r = parts[1].toIntOrNull()?.takeIf { it in 1..99 } ?: return null
            SessionSet(w, r)
        }
    }

    /** "SQUAT=15000,16000,16750;BENCH=…": three attempts per lift, centi-kg. Bad entries are skipped. */
    fun encodeAttempts(attempts: Map<Lift, List<Long>>): String =
        attempts.entries.joinToString(";") { (lift, a) -> "${lift.name}=${a.joinToString(",")}" }

    fun decodeAttempts(raw: String?): Map<Lift, List<Long>> {
        if (raw.isNullOrEmpty()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val (name, values) = entry.split("=").takeIf { it.size == 2 } ?: return@mapNotNull null
            val lift = runCatching { Lift.valueOf(name) }.getOrNull() ?: return@mapNotNull null
            val a = values.split(",").map { it.toLongOrNull()?.takeIf { v -> v > 0 } ?: return@mapNotNull null }
            if (a.size != 3) null else lift to a
        }.toMap()
    }

    /** "SQUAT=Pause%20squat|Low-bar;BENCH=…": names URL-encoded so any text is safe. */
    fun encodeLifts(lifts: Map<Lift, List<String>>): String =
        lifts.filterValues { it.isNotEmpty() }.entries.joinToString(";") { (lift, names) ->
            lift.name + "=" + names.joinToString("|") { URLEncoder.encode(it, UTF8) }
        }

    fun decodeLifts(raw: String?): Map<Lift, List<String>> {
        if (raw.isNullOrEmpty()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val (name, values) = entry.split("=").takeIf { it.size == 2 } ?: return@mapNotNull null
            val lift = runCatching { Lift.valueOf(name) }.getOrNull() ?: return@mapNotNull null
            val names = values.split("|").mapNotNull { v -> runCatching { URLDecoder.decode(v, UTF8) }.getOrNull()?.takeIf { it.isNotBlank() } }
            lift to names
        }.toMap()
    }

    private const val UTF8 = "UTF-8"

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
