package com.happy.codes.respiro.core.domain

import java.time.LocalDate
import java.util.Locale

/** The whole log as CSV (Pro export): one row per set, oldest first, plain dots for decimals. */
object LogCsv {
    const val HEADER = "date,lift,variation,weight,unit,reps,rpe,e1rm,note"

    fun build(entries: List<LogEntry>): String = buildString {
        appendLine(HEADER)
        entries.sortedWith(compareBy<LogEntry> { it.day }.thenBy { it.createdAt }.thenBy { it.id }).forEach { e ->
            val cells = listOf(
                LocalDate.ofEpochDay(e.day).toString(),
                e.lift.name.lowercase(Locale.ROOT),
                quote(e.variation ?: ""),
                number(Weights.toUnits(e.weight)),
                e.unit.name.lowercase(Locale.ROOT),
                e.reps.toString(),
                e.rpe?.let(::number) ?: "",
                e.e1rm(e.unit)?.let { number(Math.round(it * 10) / 10.0) } ?: "",
                quote(e.note ?: ""),
            )
            appendLine(cells.joinToString(","))
        }
    }

    private fun number(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()

    /** RFC 4180: quote when the text has a comma, quote or line break; double inner quotes. */
    private fun quote(text: String): String =
        if (text.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + text.replace("\"", "\"\"") + "\"" else text
}
