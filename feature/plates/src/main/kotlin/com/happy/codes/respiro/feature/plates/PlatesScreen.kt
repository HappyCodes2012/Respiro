package com.happy.codes.respiro.feature.plates

import androidx.compose.runtime.mutableIntStateOf
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.happy.codes.respiro.core.ui.R as UiR
import com.happy.codes.respiro.core.domain.Lift
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.core.ui.ProFeature
import com.happy.codes.respiro.core.domain.Defaults
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.PlateCalculator
import com.happy.codes.respiro.core.domain.PlateResult
import com.happy.codes.respiro.core.domain.PlateStock
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.Weights
import com.happy.codes.respiro.core.ui.Format
import com.happy.codes.respiro.core.designsystem.component.Hairline
import com.happy.codes.respiro.core.designsystem.component.RespiroCard
import com.happy.codes.respiro.core.designsystem.component.RollingText
import com.happy.codes.respiro.core.designsystem.component.SectionLabel
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroMotion
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.designsystem.theme.rememberReduceMotion
import com.happy.codes.respiro.core.ui.WeightStepper
import com.happy.codes.respiro.core.ui.unitLabel
import com.happy.codes.respiro.core.ui.weightText

/** Everything the Plates modes share, resolved once per composition. */
class PlatesContext(
    val settings: UserSettings,
    val isPro: Boolean,
    val inventory: List<PlateStock>,
    val palette: PlatePalette,
) {
    val unit: WeightUnit get() = settings.unit

    /** Bar plus collars: what the bar weighs before any plate goes on. */
    val bar: Long get() = settings.loadedBar
    val collarWeight: Long get() = if (settings.collars) Defaults.collarPair(unit) else 0L
    val maxPlate: Long get() = inventory.maxOfOrNull { it.weight } ?: 1L

    /** One step = the smallest plate on both sides. */
    val step: Long get() = (inventory.filter { it.pairs > 0 }.minOfOrNull { it.weight } ?: Weights.fromUnits(1.25)) * 2
}

@Composable
fun PlatesScreen(
    loadRequest: Long?,
    onLoadHandled: () -> Unit,
    onOpenPaywall: (ProFeature?) -> Unit,
    onOpenBars: () -> Unit,
    onOpenScheme: () -> Unit,
    onLogSet: (Lift) -> Unit,
    onOpenOneRm: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlatesViewModel = hiltViewModel(),
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = ui.settings
    val isPro = ui.isPro
    val ctx = PlatesContext(
        settings = settings,
        isPro = isPro,
        inventory = settings.platesFor(isPro),
        palette = PlatePalette(settings.unit, settings.competitionColorsFor(isPro)),
    )

    var mode by rememberSaveable { mutableStateOf(PlatesMode.CALCULATOR) }
    // Someone who was on Session when Pro lapsed falls back to the calculator.
    val shown = if (mode.pro && !isPro) PlatesMode.CALCULATOR else mode
    var barSheet by rememberSaveable { mutableStateOf(false) }
    val reduceMotion = rememberReduceMotion()
    // "Load in Plates" from the Log: show the calculator with that weight.
    LaunchedEffect(loadRequest) { if (loadRequest != null) mode = PlatesMode.CALCULATOR }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModeChips(
            selected = shown,
            isPro = isPro,
            onSelect = { if (it.pro && !isPro) onOpenPaywall(ProFeature.SESSION_BARS) else mode = it },
            modifier = Modifier.padding(top = 4.dp),
        )
        AnimatedContent(
            targetState = shown,
            transitionSpec = {
                // Content slides a short way in the direction of the chip order while the old one fades out.
                if (reduceMotion) {
                    fadeIn(RespiroMotion.eased(90)) togetherWith fadeOut(RespiroMotion.eased(90))
                } else {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (slideInHorizontally(RespiroMotion.slide) { dir * it / 16 } + fadeIn(RespiroMotion.eased(240))) togetherWith
                        fadeOut(RespiroMotion.eased(120))
                }
            },
            label = "platesMode",
            modifier = Modifier.weight(1f),
        ) { m ->
            val page = Modifier.fillMaxSize()
            when (m) {
                PlatesMode.CALCULATOR -> CalculatorMode(
                    ctx,
                    incoming = loadRequest,
                    onIncomingHandled = onLoadHandled,
                    onBar = { barSheet = true },
                    maxes = ui.maxes,
                    onCollars = viewModel::setCollars,
                    onLogSet = onLogSet,
                    onOpenOneRm = onOpenOneRm,
                    modifier = page,
                )
                PlatesMode.WARMUP -> WarmupMode(
                    ctx,
                    onBar = { barSheet = true },
                    onUseCustomScheme = viewModel::useCustomWarmup,
                    onEditScheme = if (isPro) onOpenScheme else { { onOpenPaywall(ProFeature.WARMUP) } },
                    modifier = page,
                )
                PlatesMode.TRAY -> TrayMode(ctx, modifier = page)
                PlatesMode.SESSION -> SessionMode(ctx, onSave = viewModel::setSession, onSelect = viewModel::selectSessionSet, modifier = page)
            }
        }
    }

    if (barSheet) {
        BarSheet(
            bars = settings.savedBars,
            current = settings.barWeight,
            unit = settings.unit,
            isPro = isPro,
            onPick = { bar ->
                barSheet = false
                viewModel.setBarWeight(bar.weight)
            },
            onManage = {
                barSheet = false
                onOpenBars()
            },
            onLocked = {
                barSheet = false
                onOpenPaywall(ProFeature.SESSION_BARS)
            },
            onDismiss = { barSheet = false },
        )
    }
}

@Composable
private fun CalculatorMode(
    ctx: PlatesContext,
    incoming: Long?,
    onIncomingHandled: () -> Unit,
    maxes: Map<Lift, Double>,
    onBar: () -> Unit,
    onCollars: (Boolean) -> Unit,
    onLogSet: (Lift) -> Unit,
    onOpenOneRm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    var input by rememberSaveable { mutableStateOf("") }
    // Load by % of max: reads the best e1RM per lift from the Log.
    var percentMode by rememberSaveable { mutableStateOf(false) }
    var percentLift by rememberSaveable { mutableStateOf(Lift.SQUAT) }
    var percent by rememberSaveable { mutableIntStateOf(85) }
    val max = maxes[percentLift]
    LaunchedEffect(incoming) {
        if (incoming != null) {
            percentMode = false
            input = Format.centi(incoming, locale)
            onIncomingHandled()
        }
    }
    val typed = Weights.parse(input)
    val percentTarget = max?.let { roundToLoad(Weights.fromUnits(it * percent / 100.0), ctx.bar, ctx.step) }
    val target = if (percentMode) percentTarget else typed
    val invalid = !percentMode && input.isNotBlank() && typed == null
    val result = remember(target, ctx.bar, ctx.inventory) {
        target?.let { PlateCalculator.calculate(it, ctx.bar, ctx.inventory) }
    }
    val stepText = weightText(ctx.step, ctx.unit)

    BoxWithConstraints(modifier) {
        // The result card fills what the field and chips leave, but the page still scrolls
        // when the keyboard or a large font scale needs more room.
        val cardMinHeight = (maxHeight - 88.dp - 48.dp - 10.dp * 2 - 12.dp).coerceAtLeast(0.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (percentMode) {
                PercentCard(
                    lift = percentLift,
                    onLift = { percentLift = it },
                    percent = percent,
                    onPercent = { percent = it },
                    max = max,
                    target = percentTarget,
                    unit = ctx.unit,
                    onTypeWeight = {
                        percentTarget?.let { input = Format.centi(it, locale) }
                        percentMode = false
                    },
                )
                if (max == null) {
                    NoMaxCard(percentLift, onLogSet = { onLogSet(percentLift) }, onOpenOneRm = onOpenOneRm)
                    return@Column
                }
            } else {
                WeightStepper(
                    label = stringResource(R.string.plates_target_label),
                    value = input,
                    onValueChange = { input = it },
                    unit = ctx.unit,
                    placeholder = Format.centi(ctx.bar, locale),
                    invalid = invalid,
                    stepText = stepText,
                    onDecrease = { input = Format.centi(((typed ?: ctx.bar) - ctx.step).coerceAtLeast(ctx.bar), locale) },
                    onIncrease = { input = Format.centi(((typed ?: ctx.bar) + ctx.step).coerceAtMost(Weights.MAX_INPUT_UNITS * Weights.SCALE), locale) },
                    action = { MiniChip(stringResource(R.string.plates_percent_button)) { percentMode = true } },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    BarChip(stringResource(R.string.plates_bar, weightText(ctx.settings.barWeight, ctx.unit)), onBar, Modifier.weight(1f))
                    CollarsChip(ctx.settings.collars, onCollars)
                }
            }
            val resultCd = stringResource(R.string.plates_result_cd)
            RespiroCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = cardMinHeight)
                    .semantics { contentDescription = resultCd },
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                when {
                    invalid -> Message(stringResource(UiR.string.plates_invalid), RespiroColors.Error)
                    result == null -> Message(stringResource(R.string.plates_hint), RespiroColors.Muted)
                    result is PlateResult.BelowBar -> Message(
                        stringResource(R.string.plates_below_bar, weightText(result.bar, ctx.unit)),
                        RespiroColors.Error,
                    )
                    result is PlateResult.Loaded -> LoadedPlates(result, ctx)
                }
            }
        }
    }
}

@Composable
private fun Message(text: String, color: Color) {
    Text(text, style = RespiroType.Caption, color = color)
}

@Composable
private fun LoadedPlates(result: PlateResult.Loaded, ctx: PlatesContext) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { PlatesSummary(result, ctx) }
    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { LoadedTotal(result, ctx) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlatesSummary(result: PlateResult.Loaded, ctx: PlatesContext) {
    val locale = currentLocale()
    if (result.perSide.isEmpty()) {
        Text(stringResource(R.string.plates_bar_only), style = RespiroType.Body, color = RespiroColors.Chalk)
        return
    }
    val listText = result.perSide.joinToString(" · ") { Format.centi(it, locale) }
    val drawingCd = stringResource(R.string.plates_drawing_cd, listText)
    BarbellDrawing(
        perSide = result.perSide,
        maxPlate = ctx.maxPlate,
        palette = ctx.palette,
        collars = ctx.settings.collars,
        modifier = Modifier
            .fillMaxWidth()
            .height(113.dp)
            .semantics { contentDescription = drawingCd },
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val count = pluralStringResource(R.plurals.plates_per_side_count, result.perSide.size, result.perSide.size)
        val label = if (ctx.settings.collars) {
            count + " · " + stringResource(R.string.plates_collar_each, weightText(ctx.collarWeight / 2, ctx.unit))
        } else {
            count
        }
        SectionLabel(label)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            result.perSide.forEachIndexed { i, plate ->
                // Keyed by slot and weight: unchanged chips stay put, new ones pop in one after another.
                key(i, plate) {
                    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
                    AnimatedVisibility(
                        visibleState = shown,
                        enter = fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM, delay = 40 * i)) +
                            scaleIn(RespiroMotion.gentle(), initialScale = 0.8f),
                    ) { PlateChip(plate, ctx.palette) }
                }
            }
        }
    }
}

@Composable
private fun LoadedTotal(result: PlateResult.Loaded, ctx: PlatesContext) {
    val locale = currentLocale()
    Hairline(color = RespiroColors.Divider)
    Row(verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SectionLabel(stringResource(R.string.plates_loaded))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RollingText(Format.centi(result.total, locale), style = RespiroType.Total.copy(fontSize = 58.sp, lineHeight = 58.sp), color = RespiroColors.Accent)
                Text(
                    unitLabel(ctx.unit),
                    style = RespiroType.Unit.copy(fontSize = 24.sp),
                    color = RespiroColors.Chalk,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
        LoadBreakdown(bar = ctx.settings.barWeight, collars = ctx.collarWeight, plates = result.total - ctx.bar)
    }
    if (!result.exact) {
        Text(
            stringResource(R.string.plates_remainder, weightText(result.total, ctx.unit), weightText(result.remainder, ctx.unit)),
            style = RespiroType.Caption,
            color = RespiroColors.Error,
        )
    }
}
