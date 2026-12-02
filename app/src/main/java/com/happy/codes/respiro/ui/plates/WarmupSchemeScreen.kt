package com.happy.codes.respiro.ui.plates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.domain.WarmupGenerator
import com.happy.codes.respiro.domain.WarmupScheme
import com.happy.codes.respiro.domain.WarmupStep
import com.happy.codes.respiro.domain.Weights
import com.happy.codes.respiro.ui.Format
import com.happy.codes.respiro.ui.components.GhostButton
import com.happy.codes.respiro.ui.components.NumberInput
import com.happy.codes.respiro.ui.components.PillButton
import com.happy.codes.respiro.ui.components.RespiroCard
import com.happy.codes.respiro.ui.components.SectionLabel
import com.happy.codes.respiro.ui.components.caps
import com.happy.codes.respiro.ui.currentLocale
import com.happy.codes.respiro.ui.theme.RespiroColors
import com.happy.codes.respiro.ui.theme.RespiroType
import com.happy.codes.respiro.ui.weightText
import kotlinx.coroutines.launch

/** Editable step: percent text is ignored for the bar-only first step. */
private class EditStep(val barOnly: Boolean, percent: String, reps: String) {
    var percent by mutableStateOf(percent)
    var reps by mutableStateOf(reps)

    fun toStep(): WarmupStep? {
        val r = reps.toIntOrNull()?.takeIf { it in 1..99 } ?: return null
        if (barOnly) return WarmupStep.bar(r)
        val p = percent.toIntOrNull()?.takeIf { it in 1..100 } ?: return null
        return WarmupStep.of(p, r)
    }
}

private fun WarmupScheme.toEdit(): List<EditStep> = steps.map { EditStep(it.barOnly, it.percent?.toString() ?: "", it.reps.toString()) }

/** Warm-up scheme editor (Pro): name, steps as % of work weight and reps, and a live preview. */
@Composable
fun WarmupSchemeScreen(onSaved: () -> Unit, modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    val loaded by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val settings = loaded ?: return
    val locale = currentLocale()
    val start = settings.customWarmup ?: WarmupScheme.STANDARD
    val defaultName = stringResource(R.string.scheme_default_name)

    var name by rememberSaveable { mutableStateOf(start.name.ifBlank { defaultName }) }
    val steps = remember { mutableStateListOf<EditStep>().apply { addAll(start.toEdit()) } }
    val parsed = steps.map { it.toStep() }
    val valid = name.isNotBlank() && parsed.all { it != null } && parsed.isNotEmpty()

    // Preview at a round working weight: 140 kg or 315 lb, the design's example.
    val previewWork = if (settings.unit == com.happy.codes.respiro.domain.WeightUnit.KG) Weights.fromUnits(140.0) else Weights.fromUnits(315.0)
    val preview = if (valid) {
        WarmupGenerator.generate(previewWork, settings.loadedBar, settings.plates, WarmupScheme(name, parsed.filterNotNull()))
    } else {
        emptyList()
    }

    Column(
        modifier = modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val nameCd = stringResource(R.string.scheme_name)
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .background(RespiroColors.Card, RoundedCornerShape(24.dp))
                .border(BorderStroke(2.dp, RespiroColors.Accent), RoundedCornerShape(24.dp))
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            SectionLabel(nameCd)
            BasicTextField(
                value = name,
                onValueChange = { name = it.take(24) },
                singleLine = true,
                textStyle = RespiroType.NumeralSmall.copy(fontSize = 26.sp, lineHeight = 28.sp, color = RespiroColors.Chalk),
                cursorBrush = SolidColor(RespiroColors.Accent),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = nameCd },
            )
        }

        RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionLabel(stringResource(R.string.scheme_steps), modifier = Modifier.padding(bottom = 4.dp))
            steps.forEachIndexed { i, step ->
                StepRow(i + 1, step, canRemove = !step.barOnly, onRemove = { steps.removeAt(i) })
            }
            PillButton(
                onClick = {
                    val last = parsed.lastOrNull()?.percent ?: 40
                    steps += EditStep(false, (last + 10).coerceAtMost(95).toString(), "1")
                },
                enabled = steps.size < WarmupScheme.MAX_STEPS,
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentColor = RespiroColors.Accent,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(2.dp, RespiroColors.Dashed),
                modifier = Modifier
                    .padding(top = 6.dp, end = 8.dp)
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(painterResource(R.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.scheme_add_step), style = RespiroType.Body.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }
        }

        if (preview.isNotEmpty()) {
            RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(stringResource(R.string.scheme_preview, weightText(previewWork, settings.unit)))
                Text(
                    preview.joinToString("  ·  ") { Format.centi(it.weight, locale) },
                    style = RespiroType.NumeralSmall,
                    color = RespiroColors.Chalk,
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            GhostButton(
                text = stringResource(R.string.scheme_reset),
                onClick = {
                    steps.clear()
                    steps.addAll(WarmupScheme.STANDARD.toEdit())
                },
            )
            PillButton(
                onClick = {
                    val scheme = WarmupScheme(name.trim(), parsed.filterNotNull())
                    scope.launch {
                        container.settings.setCustomWarmup(scheme)
                        onSaved()
                    }
                },
                enabled = valid,
                containerColor = RespiroColors.Accent,
                contentColor = RespiroColors.Ground,
                disabledContainerColor = RespiroColors.Raised,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            ) {
                Text(stringResource(R.string.scheme_save).caps(), style = RespiroType.ButtonSmall)
            }
        }
    }
}

@Composable
private fun StepRow(number: Int, step: EditStep, canRemove: Boolean, onRemove: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (step.barOnly) {
            Row(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(RespiroColors.Chip, RoundedCornerShape(24.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.scheme_empty_bar), style = RespiroType.NumeralSmall, color = RespiroColors.Muted, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.scheme_fixed), style = RespiroType.Label, color = RespiroColors.Dim)
            }
        } else {
            val cd = stringResource(R.string.scheme_percent_cd, number)
            Row(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(RespiroColors.Raised, RoundedCornerShape(24.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NumberInput(
                    value = step.percent,
                    onValueChange = { step.percent = it.filter(Char::isDigit).take(3) },
                    style = RespiroType.Numeral.copy(fontSize = 26.sp),
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier
                        .width(44.dp)
                        .semantics { contentDescription = cd },
                )
                Text(stringResource(R.string.scheme_percent_of_work), style = RespiroType.CaptionSmall.copy(fontSize = 14.sp), color = RespiroColors.Muted, maxLines = 1)
            }
        }
        val repsCd = stringResource(R.string.scheme_reps_cd, number)
        Row(
            Modifier
                .width(76.dp)
                .height(48.dp)
                .background(RespiroColors.Raised, RoundedCornerShape(24.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("×", style = RespiroType.Numeral.copy(fontSize = 26.sp), color = RespiroColors.Muted)
            NumberInput(
                value = step.reps,
                onValueChange = { step.reps = it.filter(Char::isDigit).take(2) },
                style = RespiroType.Numeral.copy(fontSize = 26.sp),
                keyboardType = KeyboardType.Number,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = repsCd },
            )
        }
        if (canRemove) {
            IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.scheme_remove_step_cd, number), tint = RespiroColors.Muted, modifier = Modifier.size(20.dp))
            }
        } else {
            Spacer(Modifier.width(40.dp))
        }
    }
}
