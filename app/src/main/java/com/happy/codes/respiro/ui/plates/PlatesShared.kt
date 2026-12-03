package com.happy.codes.respiro.ui.plates

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.R
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.domain.SavedBar
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.ui.Format
import com.happy.codes.respiro.ui.components.NumberInput
import com.happy.codes.respiro.ui.components.PillButton
import com.happy.codes.respiro.ui.components.ProBadge
import com.happy.codes.respiro.ui.components.RespiroCard
import com.happy.codes.respiro.ui.components.RespiroSwitch
import com.happy.codes.respiro.ui.components.caps
import com.happy.codes.respiro.ui.currentLocale
import com.happy.codes.respiro.ui.theme.RespiroColors
import com.happy.codes.respiro.ui.theme.RespiroDimens
import com.happy.codes.respiro.ui.theme.RespiroMotion
import com.happy.codes.respiro.ui.theme.RespiroShapes
import com.happy.codes.respiro.ui.theme.RespiroType
import com.happy.codes.respiro.ui.unitLabel
import com.happy.codes.respiro.ui.weightText

/** The four tools on the Plates tab, in chip order. */
enum class PlatesMode(val label: Int, val pro: Boolean = false) {
    CALCULATOR(R.string.plates_mode_calculator),
    WARMUP(R.string.plates_mode_warmup),
    TRAY(R.string.plates_mode_tray),
    SESSION(R.string.plates_mode_session, pro = true),
}

/** Horizontally scrolling mode chips. A Pro chip shows its badge to Free users and opens the paywall instead. */
@Composable
fun ModeChips(selected: PlatesMode, isPro: Boolean, onSelect: (PlatesMode) -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.plates_modes_cd)
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .selectableGroup()
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PlatesMode.entries.forEach { mode ->
            val isSelected = mode == selected
            val border by animateColorAsState(if (isSelected) RespiroColors.Accent else Color.Transparent, RespiroMotion.eased(240), label = "chipBorder")
            val container by animateColorAsState(if (isSelected) RespiroColors.Card else RespiroColors.Chip, RespiroMotion.eased(240), label = "chipFill")
            val text by animateColorAsState(if (isSelected) RespiroColors.Accent else RespiroColors.Chalk, RespiroMotion.eased(240), label = "chipText")
            Row(
                Modifier
                    .height(RespiroDimens.TouchTarget)
                    .clip(RoundedCornerShape(24.dp))
                    .background(container)
                    .border(2.dp, border, RoundedCornerShape(24.dp))
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(mode) })
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(mode.label), style = RespiroType.Body.copy(fontWeight = FontWeight.Bold), color = text, maxLines = 1)
                if (mode.pro && !isPro) ProBadge(subtle = true)
            }
        }
    }
}

/** Square ± tile beside a weight field. */
@Composable
fun StepTile(icon: Int, description: String, onClick: () -> Unit) {
    PillButton(
        onClick = onClick,
        containerColor = RespiroColors.Raised,
        contentColor = RespiroColors.Chalk,
        shape = RespiroShapes.Card,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .width(72.dp)
            .fillMaxHeight()
            .semantics { contentDescription = description },
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(30.dp))
    }
}

/** Big weight field with − and + tiles, as on the calculator and warm-up screens. */
@Composable
fun WeightStepper(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    unit: WeightUnit,
    placeholder: String,
    invalid: Boolean,
    stepText: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    /** Small chip at the top right of the field, such as "% of max". */
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(RespiroDimens.PlatesField),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepTile(DesignR.drawable.ic_minus, stringResource(R.string.plates_decrease_cd, stepText), onDecrease)
        RespiroCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            border = BorderStroke(2.dp, if (invalid) RespiroColors.Error else RespiroColors.Accent),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        ) {
            // The label line keeps its own small height: an action chip hangs over it without
            // pushing the big number down, and the label ends with "…" before the chip instead
            // of running underneath it.
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    label.caps(),
                    style = RespiroType.Overline,
                    color = RespiroColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (action != null) {
                    Box(Modifier.wrapContentHeight(unbounded = true)) { action() }
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberInput(
                    value = value,
                    onValueChange = { onValueChange(it.take(9)) },
                    style = RespiroType.Field,
                    placeholder = placeholder,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = label },
                )
                Text(
                    unitLabel(unit),
                    style = RespiroType.Unit.copy(fontSize = 22.sp),
                    color = RespiroColors.Muted,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
        StepTile(DesignR.drawable.ic_plus, stringResource(R.string.plates_increase_cd, stepText), onIncrease)
    }
}

/** Small rounded text chip used inside cards ("% of max", "Type weight"). */
@Composable
fun MiniChip(text: String, onClick: () -> Unit) {
    PillButton(
        onClick = onClick,
        containerColor = RespiroColors.Chip,
        contentColor = RespiroColors.Chalk,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 10.dp),
        modifier = Modifier.height(32.dp),
    ) {
        Text(text, style = RespiroType.CaptionSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

/** "Bar: 20 kg ⌄" chip. */
@Composable
fun BarChip(barText: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PillButton(
        onClick = onClick,
        containerColor = RespiroColors.Chip,
        contentColor = RespiroColors.Chalk,
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp),
        modifier = modifier.height(RespiroDimens.TouchTarget),
    ) {
        Icon(painterResource(DesignR.drawable.ic_plates), contentDescription = null, modifier = Modifier.size(22.dp))
        Text(barText, style = RespiroType.Body.copy(fontSize = 16.sp), maxLines = 1, modifier = Modifier.weight(1f, fill = false))
        Icon(painterResource(DesignR.drawable.ic_chevron_down), contentDescription = null, tint = RespiroColors.Muted, modifier = Modifier.size(18.dp))
    }
}

/** "Collars ●" switch chip beside the bar chip. */
@Composable
fun CollarsChip(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .height(RespiroDimens.TouchTarget)
            .clip(RoundedCornerShape(24.dp))
            .background(RespiroColors.Chip)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(start = 16.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.plates_collars), style = RespiroType.Body.copy(fontSize = 16.sp), color = RespiroColors.Chalk)
        RespiroSwitch(checked)
    }
}

/** Bar · Collars · Plates breakdown at the right of a total. */
@Composable
fun LoadBreakdown(bar: Long, collars: Long, plates: Long) {
    val locale = currentLocale()
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        BreakdownLine(stringResource(R.string.plates_breakdown_bar), Format.centi(bar, locale))
        if (collars > 0) BreakdownLine(stringResource(R.string.plates_breakdown_collars), Format.centi(collars, locale))
        BreakdownLine(stringResource(R.string.plates_breakdown_plates), Format.centi(plates, locale))
    }
}

@Composable
private fun BreakdownLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = RespiroType.CaptionSmall.copy(fontSize = 14.sp), color = RespiroColors.Muted)
        Text(value, style = RespiroType.CaptionSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold), color = RespiroColors.Chalk)
    }
}

/** Translated name of a saved bar. */
@Composable
fun barName(bar: SavedBar): String = when (bar.builtInKey) {
    "olympic" -> stringResource(R.string.bar_olympic)
    "womens" -> stringResource(R.string.bar_womens)
    "ssb" -> stringResource(R.string.bar_ssb)
    "trap" -> stringResource(R.string.bar_trap)
    null -> bar.name
    else -> bar.name.removePrefix(SavedBar.BUILT_IN)
}

/**
 * Saved-bars sheet. Pro users pick a bar; Free users see the list with its PRO badge and any pick
 * other than the bar already in use opens the paywall.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarSheet(
    bars: List<SavedBar>,
    current: Long,
    unit: WeightUnit,
    isPro: Boolean,
    onPick: (SavedBar) -> Unit,
    onManage: () -> Unit,
    onLocked: () -> Unit,
    onDismiss: () -> Unit,
) {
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
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.bars_title),
                    style = RespiroType.Takeover.copy(fontSize = 24.sp, letterSpacing = 0.sp),
                    color = RespiroColors.Chalk,
                    modifier = Modifier.semantics { heading() },
                )
                ProBadge(subtle = true)
            }
            // Only the first bar matching the current weight shows as picked.
            val selectedIndex = bars.indexOfFirst { it.weight == current }
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bars.forEachIndexed { i, bar ->
                    val isSelected = i == selectedIndex
                    val name = barName(bar)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) RespiroColors.Card else RespiroColors.Chip)
                            .border(2.dp, if (isSelected) RespiroColors.Accent else Color.Transparent, RoundedCornerShape(20.dp))
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { if (isSelected) onDismiss() else if (isPro) onPick(bar) else onLocked() },
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioDot(isSelected)
                        Text(name, style = RespiroType.Body.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f), maxLines = 1)
                        Text(
                            weightText(bar.weight, unit),
                            style = RespiroType.NumeralSmall.copy(fontSize = 26.sp, lineHeight = 26.sp),
                            color = if (isSelected) RespiroColors.Accent else RespiroColors.Chalk,
                        )
                    }
                }
            }
            PillButton(
                onClick = if (isPro) onManage else onLocked,
                containerColor = Color.Transparent,
                contentColor = RespiroColors.Accent,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(painterResource(DesignR.drawable.ic_edit), contentDescription = null, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.bars_manage), style = RespiroType.Body.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** Filled check circle when picked, empty ring otherwise. */
@Composable
fun RadioDot(selected: Boolean) {
    if (selected) {
        Box(Modifier.size(28.dp).background(RespiroColors.Accent, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(DesignR.drawable.ic_check), contentDescription = null, tint = RespiroColors.Ground, modifier = Modifier.size(18.dp))
        }
    } else {
        Box(Modifier.size(28.dp).border(2.dp, RespiroColors.Dashed, CircleShape))
    }
}
