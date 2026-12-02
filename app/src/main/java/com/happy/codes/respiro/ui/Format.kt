package com.happy.codes.respiro.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.happy.codes.respiro.R
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.domain.Weights
import java.text.NumberFormat
import java.util.Locale

/** Locale-aware formatting. Spanish shows "102,5"; English shows "102.5". */
object Format {

    fun number(value: Double, locale: Locale, maxFractionDigits: Int = 2, minFractionDigits: Int = 0): String =
        NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = maxFractionDigits
            minimumFractionDigits = minFractionDigits
            isGroupingUsed = false
        }.format(value)

    fun centi(centi: Long, locale: Locale): String = number(Weights.toUnits(centi), locale)

    /** m:ss, rounding up so the display only reads 0:00 once time is truly up. */
    fun duration(ms: Long): String {
        val total = (ms.coerceAtLeast(0) + 999) / 1000
        return String.format(Locale.ROOT, "%d:%02d", total / 60, total % 60)
    }
}

@Composable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

@Composable
fun unitLabel(unit: WeightUnit): String = stringResource(
    when (unit) {
        WeightUnit.KG -> R.string.unit_kg
        WeightUnit.LB -> R.string.unit_lb
    },
)

@Composable
fun weightText(centi: Long, unit: WeightUnit): String =
    stringResource(R.string.weight_with_unit, Format.centi(centi, currentLocale()), unitLabel(unit))

@Composable
fun weightText(value: Double, unit: WeightUnit, maxFractionDigits: Int = 1): String =
    stringResource(R.string.weight_with_unit, Format.number(value, currentLocale(), maxFractionDigits), unitLabel(unit))
