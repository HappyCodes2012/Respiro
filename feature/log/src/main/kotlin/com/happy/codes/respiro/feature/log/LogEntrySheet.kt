package com.happy.codes.respiro.feature.log

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.core.ui.LiftChips
import com.happy.codes.respiro.core.ui.R as UiR
import com.happy.codes.respiro.core.domain.NewSets
import com.happy.codes.respiro.core.domain.repository.LogRepository
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.LogEntry
import com.happy.codes.respiro.core.domain.OneRepMax
import com.happy.codes.respiro.core.domain.RpeTable
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.Weights
import com.happy.codes.respiro.core.ui.Format
import com.happy.codes.respiro.core.designsystem.component.PillButton
import com.happy.codes.respiro.core.designsystem.component.SectionLabel
import com.happy.codes.respiro.core.designsystem.component.caps
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.ui.WeightStepper
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroMotion
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.ui.formatE1rm
import com.happy.codes.respiro.core.ui.formatRpe
import com.happy.codes.respiro.core.ui.liftLabel
import com.happy.codes.respiro.core.ui.unitLabel
import com.happy.codes.respiro.core.ui.weightText
import kotlinx.coroutines.launch

/**
 * What opens the quick-entry sheet: a fresh set (from the Log tab, the 1RM result or the
 * end of a rest) or an existing one to edit. [weight] is in centi-units of [unit].
 */
data class LogDraft(
    val lift: Lift,
    val weight: Long? = null,
    val unit: WeightUnit,
    val reps: Int = 5,
    val rpeHalves: Int? = null,
    val editing: LogEntry? = null,
    val variation: String? = null,
) {
    companion object {
        fun edit(entry: LogEntry) = LogDraft(entry.lift, entry.weight, entry.unit, entry.reps, entry.rpeHalves, entry, entry.variation)
    }
}

private const val MAX_REPS = OneRepMax.MAX_REPS
private val RPE_HALVES = (12..20).toList() // 6, 6.5 … 10

/**
 * Quick-entry sheet. Everything an in-gym log needs in one hand: lift, weight, reps, sets,
 * optional RPE and note. Hands the result to [onSave] (new sets) or [onUpdate] (an edit).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogEntrySheet(
    draft: LogDraft,
    step: Long,
    isPro: Boolean,
    variations: (Lift) -> List<String>,
    /** The lift's last logged set, for "same as last time". */
    lastSet: suspend (Lift) -> LogEntry?,
    onSave: (NewSets) -> Unit,
    onUpdate: (LogEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val locale = currentLocale()
    val scope = rememberCoroutineScope()
    val editing = draft.editing
    var lift by rememberSaveable { mutableStateOf(draft.lift) }
    var variation by rememberSaveable { mutableStateOf(draft.variation) }
    var weight by rememberSaveable { mutableStateOf(draft.weight?.let { Format.centi(it, locale) } ?: "") }
    var reps by rememberSaveable { mutableIntStateOf(draft.reps.coerceIn(1, MAX_REPS)) }
    var sets by rememberSaveable { mutableIntStateOf(1) }
    var rpe by rememberSaveable { mutableStateOf(draft.rpeHalves) }
    var note by rememberSaveable { mutableStateOf(editing?.note ?: "") }
    var tried by rememberSaveable { mutableStateOf(false) }

    val unit = draft.unit
    val parsed = Weights.parse(weight)?.takeIf { it > 0 }
    val weightError = tried && parsed == null
    val e1rm = parsed?.let { OneRepMax.estimate(Weights.toUnits(it), reps)?.average }
    // Pro: a second estimate that also uses how hard the set felt (RPE chart, up to 10 reps).
    val rpeE1rm = if (isPro) parsed?.let { w -> rpe?.let { RpeTable.estimate(Weights.toUnits(w), reps, it / 2.0) } } else null

    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = RespiroColors.Card,
        contentColor = RespiroColors.Chalk,
        scrimColor = RespiroColors.Scrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .background(RespiroColors.Dashed, RoundedCornerShape(2.dp)),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (editing == null) UiR.string.log_set else R.string.log_edit_title),
                    style = RespiroType.Takeover.copy(fontSize = 24.sp, letterSpacing = 0.sp),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(painterResource(DesignR.drawable.ic_close), stringResource(R.string.log_close_cd), tint = RespiroColors.Muted)
                }
            }
            LiftChips(lift, onSelect = {
                if (it != lift) variation = null
                lift = it
            })
            // Pro custom lifts: the competition lift first, then its variations.
            val options = variations(lift).let { list -> if (variation != null && variation !in list) list + variation!! else list }
            if (options.isNotEmpty()) {
                VariationChips(liftLabel(lift), options, variation, onSelect = { variation = it })
            }

            WeightStepper(
                label = stringResource(R.string.log_weight),
                value = weight,
                onValueChange = { weight = it },
                unit = unit,
                placeholder = "0",
                invalid = weightError,
                stepText = weightText(step, unit),
                onDecrease = { weight = Format.centi(((parsed ?: 0L) - step).coerceAtLeast(0L), locale) },
                onIncrease = { weight = Format.centi(((parsed ?: 0L) + step).coerceAtMost(Weights.MAX_INPUT_UNITS * Weights.SCALE), locale) },
            )
            if (weightError) {
                Text(stringResource(R.string.log_error_weight, unitLabel(unit)), style = RespiroType.CaptionSmall, color = RespiroColors.Error)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CountStepper(stringResource(R.string.log_reps), reps, 1..MAX_REPS, { reps = it }, Modifier.weight(1f))
                if (editing == null) {
                    CountStepper(stringResource(R.string.log_sets), sets, 1..LogRepository.MAX_SETS, { sets = it }, Modifier.weight(1f))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(stringResource(R.string.log_rpe_optional), modifier = Modifier.weight(1f))
                    Text("e1RM ", style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
                    Text(
                        e1rm?.let { formatE1rm(it, locale) } ?: "—",
                        style = RespiroType.NumeralSmall.copy(fontSize = 18.sp),
                        color = RespiroColors.Accent,
                    )
                    Text(" " + unitLabel(unit), style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
                }
                if (rpeE1rm != null) {
                    Text(
                        stringResource(R.string.log_rpe_e1rm, formatE1rm(rpeE1rm, locale) + " " + unitLabel(unit)),
                        style = RespiroType.CaptionSmall,
                        color = RespiroColors.Muted,
                        modifier = Modifier.align(Alignment.End),
                    )
                }
                RpeChips(rpe, onSelect = { rpe = if (rpe == it) null else it })
            }

            val noteCd = stringResource(R.string.log_note)
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .background(RespiroColors.Chip, RoundedCornerShape(26.dp))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                if (note.isEmpty()) Text(noteCd, style = RespiroType.Body, color = RespiroColors.Dim)
                BasicTextField(
                    value = note,
                    onValueChange = { note = it.take(120) },
                    textStyle = RespiroType.Body.copy(color = RespiroColors.Chalk),
                    cursorBrush = SolidColor(RespiroColors.Accent),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = noteCd },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (editing == null) {
                    PillButton(
                        onClick = {
                            scope.launch {
                                val last = lastSet(lift) ?: return@launch
                                weight = Format.centi(last.weightIn(unit), locale)
                                reps = last.reps.coerceIn(1, MAX_REPS)
                                rpe = last.rpeHalves
                                variation = last.variation?.takeIf { it in variations(lift) }
                            }
                        },
                        containerColor = RespiroColors.Chip,
                        contentColor = RespiroColors.Chalk,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.height(56.dp),
                    ) {
                        Icon(painterResource(DesignR.drawable.ic_restart), contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.log_repeat_last), style = RespiroType.Body.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold))
                    }
                }
                PillButton(
                    onClick = {
                        tried = true
                        val w = parsed ?: return@PillButton
                        if (editing == null) {
                            onSave(NewSets(lift, w, unit, reps, sets, rpe, note, variation))
                        } else {
                            onUpdate(editing.copy(lift = lift, weight = w, unit = unit, reps = reps, rpeHalves = rpe, note = note.trim().ifEmpty { null }, variation = variation))
                        }
                    },
                    containerColor = RespiroColors.Accent,
                    contentColor = RespiroColors.Ground,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Text(stringResource(if (editing == null) R.string.log_save else R.string.log_save_changes).caps(), style = RespiroType.ButtonSmall)
                }
            }
        }
    }
}

/** "Squat · Pause squat · Low-bar…": null is the competition lift. */
@Composable
private fun VariationChips(main: String, options: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    val cd = stringResource(R.string.log_variations_cd)
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .semantics { contentDescription = cd },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (listOf<String?>(null) + options).forEach { option ->
            val on = option == selected
            val border by animateColorAsState(if (on) RespiroColors.Accent else Color.Transparent, RespiroMotion.eased(), label = "varBorder")
            val shape = RoundedCornerShape(18.dp)
            Box(
                Modifier
                    .height(40.dp)
                    .clip(shape)
                    .background(if (on) RespiroColors.Card else RespiroColors.Chip)
                    .border(2.dp, border, shape)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(option) })
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(option ?: main, style = RespiroType.Body.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = if (on) RespiroColors.Accent else RespiroColors.Chalk, maxLines = 1)
            }
        }
    }
}

/** − value + stepper for reps and sets. */
@Composable
private fun CountStepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .height(64.dp)
            .background(RespiroColors.Chip, RoundedCornerShape(22.dp))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SmallStep(DesignR.drawable.ic_minus, stringResource(R.string.log_less_cd, label), enabled = value > range.first) { onChange(value - 1) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("$value", style = RespiroType.Numeral, color = RespiroColors.Chalk)
            Text(label, style = RespiroType.Label, color = RespiroColors.Muted, maxLines = 1)
        }
        SmallStep(DesignR.drawable.ic_plus, stringResource(R.string.log_more_cd, label), enabled = value < range.last) { onChange(value + 1) }
    }
}

@Composable
private fun SmallStep(icon: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    PillButton(
        onClick = onClick,
        enabled = enabled,
        containerColor = RespiroColors.Raised,
        contentColor = RespiroColors.Chalk,
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = description },
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(22.dp))
    }
}

/** RPE 6 to 10 in half steps; tapping the picked one clears it. */
@Composable
private fun RpeChips(selected: Int?, onSelect: (Int) -> Unit) {
    val locale = currentLocale()
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RPE_HALVES.forEach { halves ->
            val on = halves == selected
            val border by animateColorAsState(if (on) RespiroColors.Accent else Color.Transparent, RespiroMotion.eased(), label = "rpeBorder")
            val text by animateColorAsState(if (on) RespiroColors.Accent else RespiroColors.Chalk, RespiroMotion.eased(), label = "rpeText")
            val shape = RoundedCornerShape(16.dp)
            Box(
                Modifier
                    .widthIn(min = 52.dp)
                    .height(48.dp)
                    .clip(shape)
                    .background(if (on) RespiroColors.Card else RespiroColors.Chip)
                    .border(2.dp, border, shape)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(halves) })
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(formatRpe(halves, locale), style = RespiroType.NumeralSmall, color = text)
            }
        }
    }
}
