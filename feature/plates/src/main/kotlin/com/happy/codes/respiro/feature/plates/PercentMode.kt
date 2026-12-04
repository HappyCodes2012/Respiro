package com.happy.codes.respiro.feature.plates

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.core.ui.R as UiR
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.ui.Format
import com.happy.codes.respiro.core.designsystem.component.PillButton
import com.happy.codes.respiro.core.designsystem.component.RespiroCard
import com.happy.codes.respiro.core.designsystem.component.RingLogo
import com.happy.codes.respiro.core.designsystem.component.SectionLabel
import com.happy.codes.respiro.core.designsystem.component.caps
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.ui.LiftChips
import com.happy.codes.respiro.core.ui.e1rmText
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroMotion
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.ui.weightText
import kotlin.math.roundToLong

private val PERCENTS = listOf(70, 75, 80, 85, 90, 95)

/**
 * Nearest weight the plates can make: the bar plus a whole number of [step]s (two of the
 * smallest plate), never below the bar. 85% of 163.5 kg = 139 kg → 140 kg on a 20 kg bar.
 */
fun roundToLoad(value: Long, bar: Long, step: Long): Long {
    if (value <= bar || step <= 0) return bar
    return bar + ((value - bar).toDouble() / step).roundToLong() * step
}

/** Load by % of max: lift, percentage and the sum, with the max taken from the Log. */
@Composable
fun PercentCard(
    lift: Lift,
    onLift: (Lift) -> Unit,
    percent: Int,
    onPercent: (Int) -> Unit,
    max: Double?,
    target: Long?,
    unit: WeightUnit,
    onTypeWeight: () -> Unit,
) {
    val locale = currentLocale()
    val cd = stringResource(R.string.plates_percent_cd)
    RespiroCard(
        Modifier
            .fillMaxWidth()
            .semantics { contentDescription = cd },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(stringResource(R.string.plates_percent_title), modifier = Modifier.weight(1f))
            MiniChip(stringResource(R.string.plates_percent_type), onTypeWeight)
        }
        LiftChips(lift, onLift)
        Row(
            Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PERCENTS.forEach { p ->
                val on = p == percent && max != null
                val border by animateColorAsState(if (on) RespiroColors.Accent else Color.Transparent, RespiroMotion.eased(), label = "pctBorder")
                val text = when {
                    max == null -> RespiroColors.Disabled
                    on -> RespiroColors.Accent
                    else -> RespiroColors.Chalk
                }
                val shape = RoundedCornerShape(16.dp)
                Box(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(shape)
                        .background(if (on) RespiroColors.Card else RespiroColors.Chip)
                        .border(2.dp, border, shape)
                        .selectable(selected = on, enabled = max != null, role = Role.RadioButton, onClick = { onPercent(p) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(UiR.string.percent_value, p), style = RespiroType.NumeralSmall.copy(fontSize = 21.sp), color = text, maxLines = 1)
                }
            }
        }
        if (max != null && target != null) {
            Text(
                stringResource(
                    R.string.plates_percent_line,
                    percent,
                    e1rmText(max, unit),
                    Format.number(max * percent / 100.0, locale, maxFractionDigits = 1, minFractionDigits = 1),
                    weightText(target, unit),
                ),
                style = RespiroType.Caption,
                color = RespiroColors.Muted,
            )
        }
    }
}

/** No max for this lift yet: point at the two ways to get one. */
@Composable
fun NoMaxCard(lift: Lift, onLogSet: () -> Unit, onOpenOneRm: () -> Unit) {
    val title = stringResource(
        when (lift) {
            Lift.SQUAT -> R.string.plates_percent_empty_squat
            Lift.BENCH -> R.string.plates_percent_empty_bench
            Lift.DEADLIFT -> R.string.plates_percent_empty_deadlift
        },
    )
    RespiroCard(
        Modifier
            .fillMaxWidth()
            .semantics { contentDescription = title },
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RingLogo(size = 44.dp, strokeRatio = 3.2f / 28f, color = RespiroColors.Dashed)
        Text(title, style = RespiroType.Takeover.copy(fontSize = 28.sp, lineHeight = 30.sp, letterSpacing = 0.sp))
        Text(stringResource(R.string.plates_percent_empty_body), style = RespiroType.Body.copy(fontWeight = FontWeight.Medium), color = RespiroColors.Muted)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(
                onClick = onLogSet,
                containerColor = RespiroColors.Accent,
                contentColor = RespiroColors.Ground,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Icon(painterResource(DesignR.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(22.dp))
                Text(stringResource(UiR.string.log_set).caps(), style = RespiroType.ButtonSmall.copy(fontSize = 22.sp))
            }
            PillButton(
                onClick = onOpenOneRm,
                containerColor = RespiroColors.Chip,
                contentColor = RespiroColors.Chalk,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.plates_percent_1rm), style = RespiroType.Body.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
