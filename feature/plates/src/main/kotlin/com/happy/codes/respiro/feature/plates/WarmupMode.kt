package com.happy.codes.respiro.feature.plates

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.core.ui.R as UiR
import com.happy.codes.respiro.core.domain.WarmupGenerator
import com.happy.codes.respiro.core.domain.WarmupSet
import com.happy.codes.respiro.core.domain.Weights
import com.happy.codes.respiro.core.ui.Format
import com.happy.codes.respiro.core.designsystem.component.Hairline
import com.happy.codes.respiro.core.designsystem.component.PillButton
import com.happy.codes.respiro.core.designsystem.component.ProBadge
import com.happy.codes.respiro.core.designsystem.component.RespiroCard
import com.happy.codes.respiro.core.designsystem.component.SectionLabel
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.ui.WeightStepper
import com.happy.codes.respiro.core.ui.unitLabel
import com.happy.codes.respiro.core.ui.weightText

@Composable
fun WarmupMode(
    ctx: PlatesContext,
    onBar: () -> Unit,
    onUseCustomScheme: (Boolean) -> Unit,
    onEditScheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    var input by rememberSaveable { mutableStateOf("") }
    val work = Weights.parse(input)
    val invalid = input.isNotBlank() && work == null
    val scheme = ctx.settings.warmupFor(ctx.isPro)
    val sets = remember(work, ctx.bar, ctx.inventory, scheme) {
        work?.let { WarmupGenerator.generate(it, ctx.bar, ctx.inventory, scheme) } ?: emptyList()
    }

    Column(
        modifier = modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        WeightStepper(
            label = stringResource(R.string.warmup_work_label),
            value = input,
            onValueChange = { input = it },
            unit = ctx.unit,
            placeholder = Format.centi(ctx.bar, locale),
            invalid = invalid,
            stepText = weightText(ctx.step, ctx.unit),
            onDecrease = { input = Format.centi(((work ?: ctx.bar) - ctx.step).coerceAtLeast(ctx.bar), locale) },
            onIncrease = { input = Format.centi(((work ?: ctx.bar) + ctx.step).coerceAtMost(Weights.MAX_INPUT_UNITS * Weights.SCALE), locale) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            SchemePicker(
                ctx = ctx,
                currentName = if (scheme.name.isBlank()) stringResource(R.string.warmup_standard) else scheme.name,
                onPickStandard = { onUseCustomScheme(false) },
                onPickCustom = { onUseCustomScheme(true) },
                onNew = onEditScheme,
                modifier = Modifier.weight(1f),
            )
            BarChip(weightText(ctx.settings.barWeight, ctx.unit), onBar)
        }
        val rampCd = stringResource(R.string.warmup_ramp_cd)
        RespiroCard(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = rampCd },
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val title = if (work != null && sets.isNotEmpty()) {
                    stringResource(R.string.warmup_ramp_title, weightText(work, ctx.unit))
                } else {
                    stringResource(R.string.warmup_ramp_cd)
                }
                SectionLabel(title, modifier = Modifier.weight(1f))
                PillButton(
                    onClick = onEditScheme,
                    containerColor = RespiroColors.Chip,
                    contentColor = RespiroColors.Chalk,
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.heightIn(min = 36.dp),
                ) {
                    Icon(painterResource(DesignR.drawable.ic_edit), contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.warmup_edit), style = RespiroType.CaptionSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold))
                    if (!ctx.isPro) ProBadge(subtle = true)
                }
            }
            if (sets.isEmpty()) {
                Text(
                    stringResource(if (invalid) UiR.string.plates_invalid else R.string.warmup_hint),
                    style = RespiroType.Caption,
                    color = if (invalid) RespiroColors.Error else RespiroColors.Muted,
                    modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                )
            } else {
                sets.forEachIndexed { i, set ->
                    if (i > 0) Hairline(color = RespiroColors.Divider)
                    RampRow(i + 1, set, ctx)
                }
            }
        }
    }
}

@Composable
private fun SchemePicker(
    ctx: PlatesContext,
    currentName: String,
    onPickStandard: () -> Unit,
    onPickCustom: () -> Unit,
    onNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        PillButton(
            onClick = { open = true },
            containerColor = RespiroColors.Chip,
            contentColor = RespiroColors.Chalk,
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(start = 18.dp, end = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(currentName, style = RespiroType.Body.copy(fontSize = 16.sp), maxLines = 1, modifier = Modifier.weight(1f))
            Icon(painterResource(DesignR.drawable.ic_chevron_down), contentDescription = null, tint = RespiroColors.Muted, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = RespiroColors.Raised) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.warmup_standard), style = RespiroType.Body) },
                onClick = { open = false; onPickStandard() },
            )
            val custom = ctx.settings.customWarmup
            if (custom != null && ctx.isPro) {
                DropdownMenuItem(
                    text = { Text(custom.name.ifBlank { stringResource(R.string.scheme_default_name) }, style = RespiroType.Body) },
                    onClick = { open = false; onPickCustom() },
                )
            }
            DropdownMenuItem(
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.warmup_edit), style = RespiroType.Body)
                        if (!ctx.isPro) ProBadge(subtle = true)
                    }
                },
                onClick = { open = false; onNew() },
            )
        }
    }
}

@Composable
private fun RampRow(number: Int, set: WarmupSet, ctx: PlatesContext) {
    val locale = currentLocale()
    val platesText = set.perSide.joinToString(" + ") { Format.centi(it, locale) }
    val detail = when {
        set.step.percent == null -> stringResource(R.string.warmup_bar_only)
        set.perSide.isEmpty() -> stringResource(R.string.warmup_step_no_plates, set.step.percent!!)
        else -> stringResource(R.string.warmup_step_plates, set.step.percent!!, platesText)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(28.dp)
                .border(2.dp, RespiroColors.Dashed, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", style = RespiroType.NumeralSmall.copy(fontSize = 15.sp, lineHeight = 15.sp), color = RespiroColors.Muted)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(Format.centi(set.weight, locale), style = RespiroType.Numeral.copy(fontSize = 32.sp, lineHeight = 32.sp), color = RespiroColors.Chalk)
                Text(
                    stringResource(UiR.string.warmup_reps, unitLabel(ctx.unit), set.step.reps),
                    style = RespiroType.Caption,
                    color = RespiroColors.Muted,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            Text(detail, style = RespiroType.CaptionSmall.copy(fontSize = 14.sp), color = RespiroColors.Muted)
        }
        BarbellDrawing(
            perSide = set.perSide,
            maxPlate = ctx.maxPlate,
            palette = ctx.palette,
            collars = ctx.settings.collars,
            modifier = Modifier.size(width = 88.dp, height = 40.dp),
        )
    }
}

