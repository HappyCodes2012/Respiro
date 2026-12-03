package com.happy.codes.respiro.ui.log

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.R
import com.happy.codes.respiro.core.ui.R as UiR
import com.happy.codes.respiro.domain.Lift
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.ui.Format
import com.happy.codes.respiro.ui.currentLocale
import com.happy.codes.respiro.ui.theme.RespiroColors
import com.happy.codes.respiro.ui.theme.RespiroMotion
import com.happy.codes.respiro.ui.theme.RespiroType
import com.happy.codes.respiro.ui.unitLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun liftLabel(lift: Lift): String = stringResource(
    when (lift) {
        Lift.SQUAT -> R.string.lift_squat
        Lift.BENCH -> R.string.lift_bench
        Lift.DEADLIFT -> R.string.lift_deadlift
    },
)

/** Squat · Bench · Deadlift chips, as on the Log and the % of max screens. */
@Composable
fun LiftChips(selected: Lift?, onSelect: (Lift) -> Unit, modifier: Modifier = Modifier) {
    val cd = stringResource(R.string.log_lifts_cd)
    Row(
        modifier
            .fillMaxWidth()
            .selectableGroup()
            .semantics { contentDescription = cd },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Lift.entries.forEach { lift ->
            val on = lift == selected
            val border by animateColorAsState(if (on) RespiroColors.Accent else Color.Transparent, RespiroMotion.eased(), label = "liftBorder")
            val fill by animateColorAsState(if (on) RespiroColors.Card else RespiroColors.Chip, RespiroMotion.eased(), label = "liftFill")
            val text by animateColorAsState(if (on) RespiroColors.Accent else RespiroColors.Chalk, RespiroMotion.eased(), label = "liftText")
            val shape = RoundedCornerShape(18.dp)
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(shape)
                    .background(fill)
                    .border(2.dp, border, shape)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(lift) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    liftLabel(lift),
                    style = RespiroType.Body.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                    color = text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** e1RM rounded to the nearest half unit, as the design shows it ("166.5", "162"). */
fun formatE1rm(value: Double, locale: Locale): String =
    Format.number((value * 2).roundToLong() / 2.0, locale, maxFractionDigits = 1)

/** Same as the composable [e1rmText], for messages built outside composition (snackbars). */
fun e1rmText(resources: Resources, value: Double, unit: WeightUnit): String {
    val locale = resources.configuration.locales[0]
    val unitText = resources.getString(if (unit == WeightUnit.KG) UiR.string.unit_kg else UiR.string.unit_lb)
    return resources.getString(UiR.string.weight_with_unit, formatE1rm(value, locale), unitText)
}

@Composable
fun e1rmText(value: Double, unit: WeightUnit): String =
    stringResource(UiR.string.weight_with_unit, formatE1rm(value, currentLocale()), unitLabel(unit))

/** "8" or "7.5". */
fun formatRpe(halves: Int, locale: Locale): String = Format.number(halves / 2.0, locale, maxFractionDigits = 1)

/** "Wed 2 Dec" in the user's language and date order. */
fun dayLabel(epochDay: Long, locale: Locale): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, "EEEdMMM")
    return DateTimeFormatter.ofPattern(pattern, locale).format(LocalDate.ofEpochDay(epochDay))
}
