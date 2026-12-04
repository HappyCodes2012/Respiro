package com.happy.codes.respiro.feature.log

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.core.ui.LiftChips
import com.happy.codes.respiro.core.ui.R as UiR
import com.happy.codes.respiro.core.ui.ProFeature
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.LiftSummary
import com.happy.codes.respiro.core.domain.LogEntry
import com.happy.codes.respiro.core.domain.LogStats
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.ui.Format
import com.happy.codes.respiro.core.designsystem.component.Hairline
import com.happy.codes.respiro.core.designsystem.component.PillButton
import com.happy.codes.respiro.core.designsystem.component.ProBadge
import com.happy.codes.respiro.core.designsystem.component.RespiroCard
import com.happy.codes.respiro.core.designsystem.component.RingLogo
import com.happy.codes.respiro.core.designsystem.component.SectionLabel
import com.happy.codes.respiro.core.designsystem.component.caps
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroMotion
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.designsystem.theme.popIn
import com.happy.codes.respiro.core.designsystem.theme.rememberReduceMotion
import com.happy.codes.respiro.core.ui.dayLabel
import com.happy.codes.respiro.core.ui.e1rmText
import com.happy.codes.respiro.core.ui.formatE1rm
import com.happy.codes.respiro.core.ui.formatRpe
import com.happy.codes.respiro.core.ui.unitLabel
import com.happy.codes.respiro.core.ui.weightText
import kotlinx.coroutines.delay

/** A save that beat the lift's best e1RM: drives the PR moment on the Log tab. */
data class PrFlash(val lift: Lift, val ids: Set<Long>, val previousBest: Double?, val main: Boolean = true)

private enum class LogPage(val label: Int, val pro: Boolean = false) {
    HISTORY(R.string.log_tab_history),
    PROGRESS(R.string.log_tab_progress),
    MEET(R.string.log_tab_meet, pro = true),
}

@Composable
fun LogScreen(
    lift: Lift,
    onLift: (Lift) -> Unit,
    pr: PrFlash?,
    onPrShown: () -> Unit,
    onLogSet: (Lift) -> Unit,
    onEdit: (LogEntry) -> Unit,
    onDelete: (LogEntry) -> Unit,
    onLoadInPlates: (LogEntry) -> Unit,
    onOpenOneRm: () -> Unit,
    onOpenPaywall: (ProFeature?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LogViewModel = hiltViewModel(),
) {
    LaunchedEffect(lift) { viewModel.show(lift) }
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val isPro = ui.isPro
    val settings = ui.settings
    val entries = ui.entries
    var chosen by rememberSaveable { mutableStateOf(LogPage.HISTORY) }
    val page = if (chosen.pro && !isPro) LogPage.HISTORY else chosen
    val unit = settings.unit

    Box(modifier) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PageTabs(page, isPro, onSelect = { if (it.pro && !isPro) onOpenPaywall(ProFeature.MEET) else chosen = it }, modifier = Modifier.padding(horizontal = 24.dp).padding(top = 4.dp))
            LiftChips(lift, onLift, Modifier.padding(horizontal = 24.dp))
            val list = entries ?: return@Column
            AnimatedContent(
                targetState = page,
                transitionSpec = { fadeIn(RespiroMotion.eased(200)) togetherWith fadeOut(RespiroMotion.eased(120)) },
                label = "logPage",
                modifier = Modifier.weight(1f),
            ) { p ->
                when {
                    list.isEmpty() -> EmptyLog(lift, onLogSet = { onLogSet(lift) }, onOpenOneRm = onOpenOneRm)
                    p == LogPage.MEET && isPro -> MeetPage(lift, settings, ui.maxesKg, viewModel::setFederation, viewModel::setMeetAttempts)
                    p == LogPage.HISTORY -> History(list, unit, ui.today, pr?.takeIf { it.lift == lift }, onPrShown, onEdit, onDelete, onLoadInPlates)
                    else -> ProgressPage(lift, list, unit, ui.today) {
                        if (isPro) ScoresCard(settings, ui.maxesKg, viewModel::setBodyweightKg, viewModel::setSex) else LockedProCards(ui.maxesKg, onOpenPaywall)
                    }
                }
            }
        }
        if (entries?.isNotEmpty() == true) {
            PillButton(
                onClick = { onLogSet(lift) },
                containerColor = RespiroColors.Accent,
                contentColor = RespiroColors.Ground,
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 22.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 16.dp)
                    .height(56.dp),
            ) {
                Icon(painterResource(DesignR.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(22.dp))
                Text(stringResource(UiR.string.log_set).caps(), style = RespiroType.ButtonSmall.copy(fontSize = 22.sp))
            }
        }
    }
}

/** History · Progress switch: a track with the picked page raised and underlined in lime. */
@Composable
private fun PageTabs(selected: LogPage, isPro: Boolean, onSelect: (LogPage) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(RespiroColors.Chip, RoundedCornerShape(24.dp))
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LogPage.entries.forEach { p ->
            val on = p == selected
            val fill by animateColorAsState(if (on) RespiroColors.Raised else Color.Transparent, RespiroMotion.eased(), label = "pageFill")
            val text by animateColorAsState(if (on) RespiroColors.Chalk else RespiroColors.Muted, RespiroMotion.eased(), label = "pageText")
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(fill)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(p) }),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(p.label), style = RespiroType.Body.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = text, maxLines = 1)
                    if (p.pro && !isPro) ProBadge(subtle = true)
                }
                if (on) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 3.dp)
                            .fillMaxWidth(0.56f)
                            .height(3.dp)
                            .background(RespiroColors.Accent, RoundedCornerShape(2.dp)),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLog(lift: Lift, onLogSet: () -> Unit, onOpenOneRm: () -> Unit) {
    val title = stringResource(
        when (lift) {
            Lift.SQUAT -> R.string.log_empty_squat
            Lift.BENCH -> R.string.log_empty_bench
            Lift.DEADLIFT -> R.string.log_empty_deadlift
        },
    )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
    ) {
        RespiroCard(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp)
                .semantics { contentDescription = title },
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            RingLogo(size = 72.dp, strokeRatio = 3.2f / 28f, color = RespiroColors.Dashed, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text(
                title.caps(),
                style = RespiroType.Takeover.copy(fontSize = 32.sp, lineHeight = 34.sp, letterSpacing = 0.04.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                stringResource(R.string.log_empty_body),
                style = RespiroType.Body.copy(fontWeight = FontWeight.Medium, lineHeight = 24.sp),
                color = RespiroColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            PillButton(
                onClick = onLogSet,
                containerColor = RespiroColors.Accent,
                contentColor = RespiroColors.Ground,
                shape = RoundedCornerShape(30.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .height(60.dp),
            ) {
                Icon(painterResource(DesignR.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(26.dp))
                Text(stringResource(R.string.log_first_set).caps(), style = RespiroType.ButtonSmall)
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
                Text(stringResource(R.string.log_estimate_1rm), style = RespiroType.Body.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun History(
    entries: List<LogEntry>,
    unit: WeightUnit,
    today: Long,
    pr: PrFlash?,
    onPrShown: () -> Unit,
    onEdit: (LogEntry) -> Unit,
    onDelete: (LogEntry) -> Unit,
    onLoadInPlates: (LogEntry) -> Unit,
) {
    val summary = remember(entries, unit, today) { LogStats.summary(entries, unit, today) }
    val prIds = remember(entries, unit) { LogStats.prIds(entries, unit) }
    val days = remember(entries) { LogStats.byDay(entries) }
    // The PR moment lasts a few seconds, then the card settles back.
    LaunchedEffect(pr) {
        if (pr != null) {
            delay(PR_HOLD_MS)
            onPrShown()
        }
    }
    val historyCd = stringResource(R.string.log_history_cd)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 96.dp),
    ) {
        if (summary != null) {
            // A variation's PR marks its row only; the card is about the competition lift.
            item(key = "summary") { SummaryCard(summary, unit, pr?.takeIf { it.main }) }
            item(key = "gap") { Box(Modifier.height(10.dp)) }
        }
        days.forEachIndexed { i, group ->
            item(key = "day-${group.day}") {
                DayCard(
                    group.day,
                    group.entries,
                    unit,
                    today,
                    prIds,
                    flashIds = pr?.ids.orEmpty(),
                    first = i == 0,
                    last = i == days.lastIndex,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onLoadInPlates = onLoadInPlates,
                    modifier = Modifier
                        .animateItem()
                        .then(if (i == 0) Modifier.semantics { contentDescription = historyCd } else Modifier),
                )
            }
        }
    }
}

private const val PR_HOLD_MS = 4_000L

@Composable
private fun SummaryCard(summary: LiftSummary, unit: WeightUnit, pr: PrFlash?) {
    val locale = currentLocale()
    val reduceMotion = rememberReduceMotion()
    val flashing = pr != null
    val border by animateColorAsState(if (flashing) RespiroColors.Accent else Color.Transparent, RespiroMotion.eased(), label = "prBorder")
    // The best e1RM counts up from the old best during the PR moment.
    val shown = remember { Animatable(summary.bestE1rm.toFloat()) }
    LaunchedEffect(summary.bestE1rm, pr) {
        val from = pr?.previousBest
        if (from != null && !reduceMotion) {
            shown.snapTo(from.toFloat())
            shown.animateTo(summary.bestE1rm.toFloat(), tween(800, delayMillis = 200, easing = RespiroMotion.Emphasized))
        } else {
            shown.snapTo(summary.bestE1rm.toFloat())
        }
    }
    val cd = stringResource(R.string.log_best_cd)
    RespiroCard(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = cd },
        border = BorderStroke(2.dp, border),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionLabel(stringResource(R.string.log_best_e1rm))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(formatE1rm(shown.value.toDouble(), locale), style = RespiroType.Total.copy(fontSize = 56.sp, lineHeight = 56.sp), color = RespiroColors.Accent)
                    Text(unitLabel(unit), style = RespiroType.Unit.copy(fontSize = 22.sp), modifier = Modifier.padding(bottom = 6.dp))
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (flashing) NewPrChip(reduceMotion)
                summary.change?.takeIf { it > 0.05 }?.let { change ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(painterResource(DesignR.drawable.ic_trend_up), contentDescription = null, tint = RespiroColors.Accent, modifier = Modifier.size(16.dp))
                        Text("+" + e1rmText(change, unit), style = RespiroType.NumeralSmall.copy(fontSize = 20.sp), color = RespiroColors.Accent)
                    }
                }
                Text(
                    stringResource(R.string.log_heaviest, Format.centi(summary.heaviest.weightIn(unit), locale), summary.heaviest.reps),
                    style = RespiroType.CaptionSmall.copy(fontSize = 14.sp),
                    color = RespiroColors.Muted,
                )
            }
        }
    }
}

/** "NEW PR" badge that pops in, with one lime ring expanding from it and fading. */
@Composable
private fun NewPrChip(reduceMotion: Boolean) {
    val ring = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduceMotion) ring.animateTo(1f, tween(700, easing = RespiroMotion.Emphasized)) }
    Box(contentAlignment = Alignment.Center) {
        if (ring.value < 1f) {
            Canvas(Modifier.size(width = 84.dp, height = 22.dp)) {
                val grow = 1f + ring.value * 1.4f
                drawRoundRect(
                    color = RespiroColors.Accent.copy(alpha = 0.6f * (1f - ring.value)),
                    topLeft = androidx.compose.ui.geometry.Offset(size.width * (1 - grow) / 2, size.height * (1 - grow) / 2),
                    size = androidx.compose.ui.geometry.Size(size.width * grow, size.height * grow),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(11.dp.toPx() * grow),
                    style = Stroke(2.dp.toPx()),
                )
            }
        }
        PrChip(stringResource(R.string.log_new_pr), Modifier.popIn())
    }
}

@Composable
private fun PrChip(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .height(22.dp)
            .background(RespiroColors.OnAccentMuted, RoundedCornerShape(11.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(painterResource(DesignR.drawable.ic_trend_up), contentDescription = null, tint = RespiroColors.Accent, modifier = Modifier.size(12.dp))
        Text(text.caps(), style = RespiroType.Badge, color = RespiroColors.Accent)
    }
}

@Composable
private fun DayCard(
    day: Long,
    sets: List<LogEntry>,
    unit: WeightUnit,
    today: Long,
    prIds: Set<Long>,
    flashIds: Set<Long>,
    first: Boolean,
    last: Boolean,
    onEdit: (LogEntry) -> Unit,
    onDelete: (LogEntry) -> Unit,
    onLoadInPlates: (LogEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val label = dayLabel(day, locale).let { if (day == today) stringResource(R.string.log_today, it) else it }
    val shape = RoundedCornerShape(
        topStart = if (first) 28.dp else 0.dp,
        topEnd = if (first) 28.dp else 0.dp,
        bottomStart = if (last) 28.dp else 0.dp,
        bottomEnd = if (last) 28.dp else 0.dp,
    )
    Column(
        modifier
            .fillMaxWidth()
            .background(RespiroColors.Card, shape)
            .padding(start = 16.dp, end = 16.dp, bottom = if (last) 6.dp else 0.dp),
    ) {
        Row(Modifier.padding(top = 12.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(label, modifier = Modifier.weight(1f).semantics { heading() })
            Text(pluralStringResource(R.plurals.log_sets_count, sets.size, sets.size), style = RespiroType.CaptionSmall, color = RespiroColors.Dim)
        }
        sets.forEachIndexed { i, set ->
            if (i > 0) Hairline(color = RespiroColors.Divider)
            SetRow(set, unit, isPr = set.id in prIds, flash = set.id in flashIds, onEdit, onDelete, onLoadInPlates)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SetRow(
    set: LogEntry,
    unit: WeightUnit,
    isPr: Boolean,
    flash: Boolean,
    onEdit: (LogEntry) -> Unit,
    onDelete: (LogEntry) -> Unit,
    onLoadInPlates: (LogEntry) -> Unit,
) {
    val locale = currentLocale()
    var menu by remember { mutableStateOf(false) }
    val e1rm = set.e1rm(unit)
    val weightShown = weightText(set.weightIn(unit), unit)
    val cd = stringResource(R.string.log_row_cd, weightShown, set.reps, e1rm?.let { e1rmText(it, unit) } ?: "—") +
        if (isPr) ", " + stringResource(R.string.log_row_pr_cd) else ""
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .combinedClickable(onClick = { menu = true }, onLongClick = { menu = true })
                .semantics(mergeDescendants = true) { contentDescription = cd },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (flash) {
                Box(
                    Modifier
                        .padding(vertical = 8.dp)
                        .width(4.dp)
                        .height(40.dp)
                        .background(RespiroColors.Accent, RoundedCornerShape(2.dp))
                        .popIn(),
                )
            }
            Column(Modifier.weight(1f)) {
                set.variation?.let { Text(it, style = RespiroType.CaptionSmall, color = RespiroColors.Accent, maxLines = 1) }
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(Format.centi(set.weightIn(unit), locale), style = RespiroType.Numeral.copy(fontSize = 32.sp, lineHeight = 32.sp))
                    Text(stringResource(UiR.string.warmup_reps, unitLabel(unit), set.reps), style = RespiroType.Caption, color = RespiroColors.Muted, modifier = Modifier.padding(bottom = 3.dp))
                    set.rpeHalves?.let {
                        Text(stringResource(R.string.log_rpe, formatRpe(it, locale)), style = RespiroType.CaptionSmall, color = RespiroColors.Dim, modifier = Modifier.padding(bottom = 4.dp))
                    }
                }
            }
            if (isPr) PrChip(stringResource(R.string.log_pr_short))
            Column(Modifier.width(56.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(e1rm?.let { formatE1rm(it, locale) } ?: "—", style = RespiroType.NumeralSmall.copy(fontSize = 24.sp), color = if (isPr) RespiroColors.Accent else RespiroColors.Chalk)
                Text("e1RM", style = RespiroType.Label, color = RespiroColors.Dim)
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = RespiroColors.Raised) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.log_menu_load, weightShown), style = RespiroType.Body) },
                leadingIcon = { Icon(painterResource(DesignR.drawable.ic_plates), contentDescription = null) },
                onClick = { menu = false; onLoadInPlates(set) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.log_menu_edit), style = RespiroType.Body) },
                leadingIcon = { Icon(painterResource(DesignR.drawable.ic_edit), contentDescription = null) },
                onClick = { menu = false; onEdit(set) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.log_menu_delete), style = RespiroType.Body, color = RespiroColors.Error) },
                leadingIcon = { Icon(painterResource(DesignR.drawable.ic_close), contentDescription = null, tint = RespiroColors.Error) },
                onClick = { menu = false; onDelete(set) },
            )
        }
    }
}
