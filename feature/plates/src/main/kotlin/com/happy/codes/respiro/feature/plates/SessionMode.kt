package com.happy.codes.respiro.feature.plates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.core.ui.R as UiR
import com.happy.codes.respiro.core.domain.Defaults
import com.happy.codes.respiro.core.domain.LoadPlanner
import com.happy.codes.respiro.core.domain.PlannedSet
import com.happy.codes.respiro.core.domain.SessionSet
import com.happy.codes.respiro.core.domain.Weights
import com.happy.codes.respiro.core.ui.Format
import com.happy.codes.respiro.core.designsystem.component.Hairline
import com.happy.codes.respiro.core.designsystem.component.NumberInput
import com.happy.codes.respiro.core.designsystem.component.PillButton
import com.happy.codes.respiro.core.designsystem.component.RespiroCard
import com.happy.codes.respiro.core.designsystem.component.SectionLabel
import com.happy.codes.respiro.core.designsystem.component.caps
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.ui.unitLabel
import com.happy.codes.respiro.core.ui.weightText

/** Session plan (Pro): the sets in order, and what to add or take off between each. [onSave] stores sets and the current index. */
@Composable
fun SessionMode(
    ctx: PlatesContext,
    onSave: (List<SessionSet>, Int) -> Unit,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sets = ctx.settings.session
    val current = ctx.settings.sessionIndex.coerceIn(0, (sets.size - 1).coerceAtLeast(0))
    val plan = remember(sets, ctx.bar, ctx.inventory) { LoadPlanner.plan(sets, ctx.bar, ctx.inventory) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    fun save(next: List<SessionSet>, index: Int = current) = onSave(next, index)

    Column(
        modifier = modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (plan.isEmpty()) {
            RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text(stringResource(R.string.session_empty), style = RespiroType.Caption, color = RespiroColors.Muted)
            }
        } else {
            CurrentSetCard(plan[current], current + 1, plan.size, ctx)
            val listCd = stringResource(R.string.session_list_cd)
            RespiroCard(
                Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = listCd },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            ) {
                plan.forEachIndexed { i, set ->
                    if (i > 0) Hairline(color = RespiroColors.Divider)
                    SetRow(
                        number = i + 1,
                        set = set,
                        state = when {
                            i < current -> RowState.DONE
                            i == current -> RowState.CURRENT
                            else -> RowState.NEXT
                        },
                        ctx = ctx,
                        editing = editing,
                        onSelect = { onSelect(i) },
                        onRemove = {
                            val next = sets.filterIndexed { j, _ -> j != i }
                            save(next, if (i < current) current - 1 else current)
                            if (next.isEmpty()) editing = false
                        },
                    )
                }
            }
        }

        if (adding || sets.isEmpty()) {
            AddSetCard(
                ctx = ctx,
                suggested = sets.lastOrNull(),
                onAdd = { set ->
                    save(sets + set)
                    adding = false
                },
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (sets.isNotEmpty() && !adding) {
                ActionButton(DesignR.drawable.ic_plus, stringResource(R.string.session_add), enabled = sets.size < Defaults.MAX_SESSION_SETS, modifier = Modifier.weight(1f)) {
                    adding = true
                    editing = false
                }
            }
            if (sets.isNotEmpty()) {
                ActionButton(
                    if (editing) DesignR.drawable.ic_check else DesignR.drawable.ic_edit,
                    stringResource(if (editing) R.string.session_done else R.string.session_edit),
                    modifier = Modifier.weight(1f),
                ) { editing = !editing }
            }
        }
    }
}

private enum class RowState { DONE, CURRENT, NEXT }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrentSetCard(set: PlannedSet, number: Int, of: Int, ctx: PlatesContext) {
    val locale = currentLocale()
    val cd = stringResource(R.string.session_current_cd)
    RespiroCard(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = cd },
        border = BorderStroke(2.dp, RespiroColors.Accent),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SectionLabel(stringResource(R.string.session_set_of, number, of), color = RespiroColors.Accent)
        BarbellDrawing(
            perSide = set.perSide,
            maxPlate = ctx.maxPlate,
            palette = ctx.palette,
            collars = ctx.settings.collars,
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
        )
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(Format.centi(set.weight, locale), style = RespiroType.Total.copy(fontSize = 52.sp, lineHeight = 52.sp), color = RespiroColors.Chalk)
            Text(
                stringResource(UiR.string.warmup_reps, unitLabel(ctx.unit), set.reps),
                style = RespiroType.Unit,
                color = RespiroColors.Muted,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        if (!set.change.none) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.session_per_side), style = RespiroType.Caption, color = RespiroColors.Muted, modifier = Modifier.align(Alignment.CenterVertically))
                set.change.add.forEach { PlateDeltaChip(it, add = true, large = true) }
                set.change.remove.forEach { PlateDeltaChip(it, add = false, large = true) }
            }
        }
        if (set.remainder != 0L) {
            Text(
                stringResource(R.string.plates_remainder, weightText(set.weight - set.remainder, ctx.unit), weightText(set.remainder, ctx.unit)),
                style = RespiroType.CaptionSmall,
                color = RespiroColors.Error,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetRow(
    number: Int,
    set: PlannedSet,
    state: RowState,
    ctx: PlatesContext,
    editing: Boolean,
    onSelect: () -> Unit,
    onRemove: () -> Unit,
) {
    val locale = currentLocale()
    val cd = stringResource(R.string.session_select_cd, number, weightText(set.weight, ctx.unit), set.reps)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = !editing, role = Role.Button, onClick = onSelect)
            .semantics(mergeDescendants = true) {
                contentDescription = cd
                selected = state == RowState.CURRENT
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepMarker(number, state)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
            Text(Format.centi(set.weight, locale), style = RespiroType.NumeralSmall.copy(fontSize = 26.sp, lineHeight = 26.sp), color = RespiroColors.Chalk)
            Text(" " + stringResource(UiR.string.warmup_reps, unitLabel(ctx.unit), set.reps), style = RespiroType.CaptionSmall.copy(fontSize = 15.sp), color = RespiroColors.Muted)
        }
        if (editing) {
            IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                Icon(
                    painterResource(DesignR.drawable.ic_close),
                    contentDescription = stringResource(R.string.session_remove_cd, number),
                    tint = RespiroColors.Muted,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                when {
                    number == 1 -> Text(stringResource(R.string.session_start), style = RespiroType.CaptionSmall.copy(fontSize = 14.sp), color = RespiroColors.Muted)
                    set.change.none -> Text(stringResource(R.string.session_no_change), style = RespiroType.CaptionSmall.copy(fontSize = 14.sp), color = RespiroColors.Muted)
                    else -> {
                        set.change.add.forEach { PlateDeltaChip(it, add = true) }
                        set.change.remove.forEach { PlateDeltaChip(it, add = false) }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepMarker(number: Int, state: RowState) {
    when (state) {
        RowState.DONE -> Box(Modifier.size(28.dp).background(RespiroColors.Accent, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(DesignR.drawable.ic_check), contentDescription = null, tint = RespiroColors.Ground, modifier = Modifier.size(18.dp))
        }
        RowState.CURRENT, RowState.NEXT -> {
            val accent = state == RowState.CURRENT
            Box(
                Modifier
                    .size(28.dp)
                    .border(2.dp, if (accent) RespiroColors.Accent else RespiroColors.Dashed, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("$number", style = RespiroType.NumeralSmall.copy(fontSize = 15.sp, lineHeight = 15.sp), color = if (accent) RespiroColors.Accent else RespiroColors.Muted)
            }
        }
    }
}

/** Inline form: weight and reps, then add. Starts from the last set so the next one is a tap or two away. */
@Composable
private fun AddSetCard(ctx: PlatesContext, suggested: SessionSet?, onAdd: (SessionSet) -> Unit) {
    val locale = currentLocale()
    var weight by rememberSaveable { mutableStateOf(suggested?.let { Format.centi(it.weight, locale) } ?: "") }
    var reps by rememberSaveable { mutableStateOf(suggested?.reps?.toString() ?: "5") }
    val w = Weights.parse(weight)?.takeIf { it >= ctx.bar }
    val r = reps.toIntOrNull()?.takeIf { it in 1..99 }
    RespiroCard(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InputBox(stringResource(R.string.session_weight_label), weight, { weight = it.take(9) }, unitLabel(ctx.unit), KeyboardType.Decimal, Modifier.weight(1f))
            InputBox(stringResource(R.string.session_reps_label), reps, { reps = it.filter(Char::isDigit).take(2) }, null, KeyboardType.Number, Modifier.width(110.dp))
        }
        PillButton(
            onClick = { if (w != null && r != null) onAdd(SessionSet(w, r)) },
            enabled = w != null && r != null,
            containerColor = RespiroColors.Accent,
            contentColor = RespiroColors.Ground,
            disabledContainerColor = RespiroColors.Raised,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(painterResource(DesignR.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.session_add).caps(), style = RespiroType.ButtonSmall.copy(fontSize = 22.sp))
        }
    }
}

@Composable
private fun InputBox(label: String, value: String, onChange: (String) -> Unit, suffix: String?, keyboard: KeyboardType, modifier: Modifier = Modifier) {
    Column(
        modifier
            .height(60.dp)
            .background(RespiroColors.Chip, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(label, style = RespiroType.Label, color = RespiroColors.Muted)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            NumberInput(
                value = value,
                onValueChange = onChange,
                style = RespiroType.NumeralSmall.copy(fontSize = 24.sp, lineHeight = 26.sp),
                keyboardType = keyboard,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = label },
            )
            if (suffix != null) Text(suffix, style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
        }
    }
}

@Composable
private fun ActionButton(icon: Int, text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    PillButton(
        onClick = onClick,
        enabled = enabled,
        containerColor = RespiroColors.Chip,
        contentColor = RespiroColors.Chalk,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.height(48.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
        Text(text, style = RespiroType.Body.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold))
    }
}

