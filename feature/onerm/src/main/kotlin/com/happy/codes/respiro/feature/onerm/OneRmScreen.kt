package com.happy.codes.respiro.feature.onerm

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.core.ui.R as UiR
import com.happy.codes.respiro.core.designsystem.component.PillButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.core.domain.OneRepMax
import com.happy.codes.respiro.core.domain.OneRmEstimate
import com.happy.codes.respiro.core.domain.OneRmFormula
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.Weights
import com.happy.codes.respiro.core.ui.Format
import com.happy.codes.respiro.core.designsystem.component.NumberInput
import com.happy.codes.respiro.core.designsystem.component.RespiroCard
import com.happy.codes.respiro.core.designsystem.component.RollingText
import com.happy.codes.respiro.core.designsystem.component.SectionLabel
import com.happy.codes.respiro.core.designsystem.component.caps
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroMotion
import com.happy.codes.respiro.core.designsystem.theme.RespiroShapes
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.ui.unitLabel
import java.util.Locale

private const val GRID_COLUMNS = 4

/** [onLogSet] receives the weight (centi-units of the current unit) and reps typed here. */
@Composable
fun OneRmScreen(onLogSet: (Long, Int) -> Unit, modifier: Modifier = Modifier, viewModel: OneRmViewModel = hiltViewModel()) {
    val unit by viewModel.unit.collectAsStateWithLifecycle()
    val locale = currentLocale()

    var weightInput by rememberSaveable { mutableStateOf("") }
    var repsInput by rememberSaveable { mutableStateOf("") }
    val weight = Weights.parse(weightInput)?.let(Weights::toUnits)
    val reps = repsInput.toIntOrNull()
    val weightError = weightInput.isNotBlank() && (weight == null || weight <= 0.0)
    val repsError = repsInput.isNotBlank() && (reps == null || reps !in 1..OneRepMax.MAX_REPS)
    val estimate = if (weight != null && reps != null) OneRepMax.estimate(weight, reps) else null

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InputCard(
                    label = stringResource(R.string.orm_weight_label),
                    value = weightInput,
                    onValueChange = { weightInput = it.take(9) },
                    unit = unitLabel(unit),
                    error = weightError,
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(1f),
                )
                InputCard(
                    label = stringResource(R.string.orm_reps_label),
                    value = repsInput,
                    onValueChange = { repsInput = it.filter(Char::isDigit).take(2) },
                    unit = null,
                    error = repsError,
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    modifier = Modifier.weight(1f),
                )
            }
            Reveal(weightError) { ErrorText(stringResource(UiR.string.plates_invalid)) }
            Reveal(repsError) { ErrorText(stringResource(R.string.orm_reps_invalid, OneRepMax.MAX_REPS)) }
        }

        // Keep the last estimate so the results can fold away smoothly after the inputs are cleared.
        var lastEstimate by remember { mutableStateOf(estimate) }
        if (estimate != null) lastEstimate = estimate

        Reveal(estimate == null) {
            Text(stringResource(R.string.orm_hint), style = RespiroType.Caption, color = RespiroColors.Muted)
        }
        AnimatedVisibility(
            visible = estimate != null,
            enter = fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM)) + expandVertically(RespiroMotion.size, expandFrom = Alignment.Top),
            exit = fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)) + shrinkVertically(RespiroMotion.size, shrinkTowards = Alignment.Top),
        ) {
            val logThis = {
                val w = Weights.parse(weightInput)
                if (w != null && reps != null) onLogSet(w, reps)
            }
            lastEstimate?.let { Results(it, unit, locale, onLogThis = logThis) }
        }
    }
}

/** Hero, per-formula cards and the percent grid; each block drifts up a beat after the one above. */
@Composable
private fun AnimatedVisibilityScope.Results(estimate: OneRmEstimate, unit: WeightUnit, locale: Locale, onLogThis: () -> Unit) {
    fun Modifier.stagger(step: Int): Modifier = animateEnterExit(
        enter = fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM, delay = STAGGER_MS * step)) +
            slideInVertically(RespiroMotion.eased(RespiroMotion.LONG, delay = STAGGER_MS * step)) { it / 4 },
    )
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        HeroCard(estimate.average, unit, estimate.reliable, locale, Modifier.stagger(0))
        // Cross-link: the set just typed goes straight into the Log's quick-entry sheet.
        PillButton(
            onClick = onLogThis,
            containerColor = RespiroColors.Chip,
            contentColor = RespiroColors.Accent,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .stagger(0)
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(painterResource(DesignR.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(22.dp))
            Text(stringResource(R.string.orm_log_this), style = RespiroType.Body.copy(fontWeight = FontWeight.Bold))
        }

        Column(Modifier.stagger(1), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(stringResource(R.string.orm_formulas))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OneRmFormula.entries.forEach { formula ->
                    RespiroCard(
                        modifier = Modifier.weight(1f),
                        shape = RespiroShapes.Chip,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            stringResource(formula.label()),
                            style = RespiroType.CaptionSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = RespiroColors.Muted,
                            maxLines = 1,
                        )
                        Text(
                            oneDecimal(estimate.byFormula.getValue(formula), locale),
                            style = RespiroType.Numeral,
                            color = RespiroColors.Chalk,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Column(Modifier.stagger(2), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(stringResource(R.string.orm_percent_table))
            OneRepMax.percentTable(estimate.average).chunked(GRID_COLUMNS).forEachIndexed { r, row ->
                Row(Modifier.stagger(3 + r), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { item ->
                        val percent = stringResource(UiR.string.percent_value, item.percent)
                        val value = oneDecimal(item.weight, locale)
                        val cd = "$percent: $value ${unitLabel(unit)}"
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .background(RespiroColors.Card, RespiroShapes.Tile)
                                .padding(horizontal = 12.dp)
                                .semantics(mergeDescendants = true) { contentDescription = cd },
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(percent, style = RespiroType.Label.copy(letterSpacing = 0.em), color = RespiroColors.Muted, maxLines = 1)
                            Text(
                                value,
                                style = RespiroType.NumeralSmall,
                                color = if (item.percent == 100) RespiroColors.Accent else RespiroColors.Chalk,
                                maxLines = 1,
                            )
                        }
                    }
                    repeat(GRID_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private const val STAGGER_MS = 45

@Composable
private fun Reveal(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(RespiroMotion.eased()) + expandVertically(RespiroMotion.size),
        exit = fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)) + shrinkVertically(RespiroMotion.size),
    ) { content() }
}

@Composable
private fun InputCard(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    unit: String?,
    error: Boolean,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
) {
    RespiroCard(
        modifier = modifier,
        shape = RespiroShapes.Field,
        border = BorderStroke(2.dp, if (error) RespiroColors.Error else RespiroColors.Line),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label.caps(), style = RespiroType.Label, color = RespiroColors.Muted, maxLines = 1)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumberInput(
                value = value,
                onValueChange = onValueChange,
                style = RespiroType.FieldSmall,
                keyboardType = keyboardType,
                imeAction = imeAction,
                placeholder = "0",
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = label },
            )
            if (unit != null) {
                Text(unit, style = RespiroType.Unit, color = RespiroColors.Muted, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
    }
}

@Composable
private fun HeroCard(value: Double, unit: WeightUnit, reliable: Boolean, locale: Locale, modifier: Modifier = Modifier) {
    val title = stringResource(R.string.orm_estimated)
    val valueText = oneDecimal(value, locale)
    val unitText = unitLabel(unit)
    RespiroCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = "$title: $valueText $unitText" },
        color = RespiroColors.Accent,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title.caps(), style = RespiroType.Overline.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold), color = RespiroColors.Ground)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RollingText(valueText, style = RespiroType.Hero, color = RespiroColors.Ground)
            Text(
                unitText,
                style = RespiroType.Unit.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold),
                color = RespiroColors.Ground,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }
        if (!reliable) {
            Text(
                stringResource(R.string.orm_unreliable, OneRepMax.RELIABLE_MAX_REPS),
                style = RespiroType.CaptionSmall,
                color = RespiroColors.OnAccentMuted,
            )
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(text, style = RespiroType.CaptionSmall, color = RespiroColors.Error)
}

/** 1RM values always show one decimal ("104,0"), as on the 1RM board. */
private fun oneDecimal(value: Double, locale: Locale): String =
    Format.number(value, locale, maxFractionDigits = 1, minFractionDigits = 1)

private fun OneRmFormula.label(): Int = when (this) {
    OneRmFormula.EPLEY -> R.string.orm_epley
    OneRmFormula.BRZYCKI -> R.string.orm_brzycki
    OneRmFormula.LOMBARDI -> R.string.orm_lombardi
}
