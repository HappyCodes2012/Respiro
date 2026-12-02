package com.happy.codes.respiro.ui.plates

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.data.UserSettings
import com.happy.codes.respiro.domain.PlateCalculator
import com.happy.codes.respiro.domain.PlateResult
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.domain.Weights
import com.happy.codes.respiro.ui.Format
import com.happy.codes.respiro.ui.components.Hairline
import com.happy.codes.respiro.ui.components.NumberInput
import com.happy.codes.respiro.ui.components.PillButton
import com.happy.codes.respiro.ui.components.RespiroCard
import com.happy.codes.respiro.ui.components.RollingText
import com.happy.codes.respiro.ui.components.SectionLabel
import com.happy.codes.respiro.ui.components.caps
import com.happy.codes.respiro.ui.currentLocale
import com.happy.codes.respiro.ui.theme.RespiroColors
import com.happy.codes.respiro.ui.theme.RespiroDimens
import com.happy.codes.respiro.ui.theme.RespiroMotion
import com.happy.codes.respiro.ui.theme.RespiroShapes
import com.happy.codes.respiro.ui.theme.RespiroType
import com.happy.codes.respiro.ui.unitLabel
import com.happy.codes.respiro.ui.weightText
import kotlin.math.pow

private val GAP = 12.dp

@Composable
fun PlatesScreen(onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val isPro by container.billing.isPro.collectAsStateWithLifecycle()
    val locale = currentLocale()

    var input by rememberSaveable { mutableStateOf("") }
    val target = Weights.parse(input)
    val invalid = input.isNotBlank() && target == null
    val plates = settings.platesFor(isPro)
    val result = remember(target, settings.barWeight, plates) {
        target?.let { PlateCalculator.calculate(it, settings.barWeight, plates) }
    }
    // One step = the smallest plate on both sides.
    val step = (plates.filter { it.pairs > 0 }.minOfOrNull { it.weight } ?: Weights.fromUnits(1.25)) * 2
    val stepText = weightText(step, settings.unit)

    BoxWithConstraints(modifier) {
        // The result card fills whatever the field row and bar chip leave, but the page still scrolls
        // when the keyboard or a large font scale needs more room.
        val cardMinHeight = (maxHeight - 16.dp - RespiroDimens.PlatesField - RespiroDimens.TouchTarget - GAP * 2).coerceAtLeast(0.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(GAP),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(RespiroDimens.PlatesField),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StepTile(
                    icon = R.drawable.ic_minus,
                    description = stringResource(R.string.plates_decrease_cd, stepText),
                    onClick = {
                        val next = ((target ?: settings.barWeight) - step).coerceAtLeast(settings.barWeight)
                        input = Format.centi(next, locale)
                    },
                )
                TargetField(
                    value = input,
                    onValueChange = { input = it.take(9) },
                    unit = settings.unit,
                    placeholder = Format.centi(settings.barWeight, locale),
                    invalid = invalid,
                    modifier = Modifier.weight(1f),
                )
                StepTile(
                    icon = R.drawable.ic_plus,
                    description = stringResource(R.string.plates_increase_cd, stepText),
                    onClick = {
                        val next = (target ?: settings.barWeight) + step
                        input = Format.centi(next.coerceAtMost(Weights.MAX_INPUT_UNITS * Weights.SCALE), locale)
                    },
                )
            }

            BarChip(weightText(settings.barWeight, settings.unit), onOpenSettings)

            RespiroCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = cardMinHeight),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 20.dp),
                // Result on top, loaded total pinned to the bottom of the card.
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                when {
                    invalid -> Message(stringResource(R.string.plates_invalid), RespiroColors.Error)
                    result == null -> Message(stringResource(R.string.plates_hint), RespiroColors.Muted)
                    result is PlateResult.BelowBar -> Message(
                        stringResource(R.string.plates_below_bar, weightText(result.bar, settings.unit)),
                        RespiroColors.Error,
                    )
                    result is PlateResult.Loaded -> LoadedPlates(result, settings.unit, plates.maxOfOrNull { it.weight } ?: 1L)
                }
            }
        }
    }
}

@Composable
private fun StepTile(icon: Int, description: String, onClick: () -> Unit) {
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

@Composable
private fun TargetField(
    value: String,
    onValueChange: (String) -> Unit,
    unit: WeightUnit,
    placeholder: String,
    invalid: Boolean,
    modifier: Modifier = Modifier,
) {
    RespiroCard(
        modifier = modifier.fillMaxHeight(),
        border = BorderStroke(2.dp, if (invalid) RespiroColors.Error else RespiroColors.Accent),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        val label = stringResource(R.string.plates_target_label)
        Text(label.caps(), style = RespiroType.Overline, color = RespiroColors.Muted, maxLines = 1)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberInput(
                value = value,
                onValueChange = onValueChange,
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
}

@Composable
private fun BarChip(barText: String, onClick: () -> Unit) {
    PillButton(
        onClick = onClick,
        containerColor = RespiroColors.Chip,
        contentColor = RespiroColors.Chalk,
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 16.dp),
        modifier = Modifier.height(RespiroDimens.TouchTarget),
    ) {
        Icon(painterResource(R.drawable.ic_plates), contentDescription = null, modifier = Modifier.size(22.dp))
        Text(stringResource(R.string.plates_bar, barText), style = RespiroType.Body.copy(fontSize = 16.sp))
        Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, tint = RespiroColors.Muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun Message(text: String, color: Color) {
    Text(text, style = RespiroType.Caption, color = color)
}

@Composable
private fun LoadedPlates(result: PlateResult.Loaded, unit: WeightUnit, maxPlate: Long) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { PlatesSummary(result, unit, maxPlate) }
    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { LoadedTotal(result, unit) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlatesSummary(result: PlateResult.Loaded, unit: WeightUnit, maxPlate: Long) {
    val locale = currentLocale()
    if (result.perSide.isEmpty()) {
        Text(stringResource(R.string.plates_bar_only), style = RespiroType.Body, color = RespiroColors.Chalk)
    } else {
        val listText = result.perSide.joinToString(" · ") { Format.centi(it, locale) }
        val drawingCd = stringResource(R.string.plates_drawing_cd, listText)
        BarbellDrawing(
            perSide = result.perSide,
            maxPlate = maxPlate,
            unit = unit,
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
                .semantics { contentDescription = drawingCd },
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(stringResource(R.string.plates_per_side))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                result.perSide.forEachIndexed { i, plate ->
                    // Keyed by slot and weight: unchanged chips stay put, new ones pop in one after another.
                    key(i, plate) {
                        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
                        AnimatedVisibility(
                            visibleState = shown,
                            enter = fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM, delay = 40 * i)) +
                                scaleIn(RespiroMotion.gentle(), initialScale = 0.8f),
                        ) { PlateChip(plate, unit) }
                    }
                }
            }
        }
        Text(
            pluralStringResource(R.plurals.plates_count, result.perSide.size, result.perSide.size),
            style = RespiroType.Caption,
            color = RespiroColors.Muted,
        )
    }
}

@Composable
private fun LoadedTotal(result: PlateResult.Loaded, unit: WeightUnit) {
    val locale = currentLocale()
    Hairline(color = RespiroColors.Divider)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionLabel(stringResource(R.string.plates_loaded))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RollingText(Format.centi(result.total, locale), style = RespiroType.Total, color = RespiroColors.Accent)
            Text(
                unitLabel(unit),
                style = RespiroType.Unit.copy(fontSize = 26.sp),
                color = RespiroColors.Chalk,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        if (!result.exact) {
            Text(
                stringResource(R.string.plates_remainder, weightText(result.total, unit), weightText(result.remainder, unit)),
                style = RespiroType.Caption,
                color = RespiroColors.Error,
            )
        }
    }
}

@Composable
private fun PlateChip(centi: Long, unit: WeightUnit) {
    Row(
        modifier = Modifier
            .height(52.dp)
            .background(RespiroColors.Inset, RespiroShapes.Chip)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(16.dp).background(plateColor(centi, unit), CircleShape))
        Text(Format.centi(centi, currentLocale()), style = RespiroType.Numeral.copy(fontWeight = FontWeight.Bold), color = RespiroColors.Chalk)
    }
}

/**
 * Side-on barbell drawn in the design's 310 × 140 viewbox: sleeves, shaft, collars, then plates
 * stacked outward from each collar, heaviest innermost.
 */
@Composable
private fun BarbellDrawing(perSide: List<Long>, maxPlate: Long, unit: WeightUnit, modifier: Modifier = Modifier) {
    val colors = perSide.map { plateColor(it, unit) }
    // Plates that were already on the bar stay; only the newly added ones slide on from the sleeve end.
    // Worked out during composition so new plates start hidden on their very first frame.
    val history = remember { PlateHistory() }
    val firstNew = remember(perSide) { history.firstNewIndex(perSide) }
    val reveal = remember(perSide) { Animatable(if (perSide.size > firstNew) 0f else 1f) }
    LaunchedEffect(reveal) {
        val added = perSide.size - firstNew
        if (added > 0) reveal.animateTo(1f, tween(PLATE_SLIDE_MS + PLATE_STAGGER_MS * (added - 1), easing = RespiroMotion.Emphasized))
    }
    Canvas(modifier) {
        val added = (perSide.size - firstNew).coerceAtLeast(1)
        // Each new plate gets its own window of the shared 0..1 reveal, staggered outward.
        fun arrival(i: Int): Float {
            if (i < firstNew) return 1f
            val slot = PLATE_STAGGER_MS.toFloat() / (PLATE_SLIDE_MS + PLATE_STAGGER_MS * (added - 1))
            val start = (i - firstNew) * slot
            val span = 1f - slot * (added - 1)
            return ((reveal.value - start) / span).coerceIn(0f, 1f)
        }
        val s = minOf(size.width / 310f, size.height / 140f)
        val ox = (size.width - 310f * s) / 2
        val oy = (size.height - 140f * s) / 2
        fun rect(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float, edge: Color? = null) {
            val tl = Offset(ox + x * s, oy + y * s)
            val sz = Size(w * s, h * s)
            drawRoundRect(color, tl, sz, CornerRadius(r * s))
            if (edge != null) drawRoundRect(edge, tl, sz, CornerRadius(r * s), style = Stroke(1.5f * s))
        }

        // Sleeves, shaft, collars.
        rect(RespiroColors.Sleeve, 4f, 63f, 94f, 14f, 3f)
        rect(RespiroColors.Sleeve, 212f, 63f, 94f, 14f, 3f)
        rect(RespiroColors.Shaft, 98f, 66f, 114f, 8f, 0f)
        rect(RespiroColors.Collar, 88f, 53f, 8f, 34f, 2f, RespiroColors.CollarEdge)
        rect(RespiroColors.Collar, 214f, 53f, 8f, 34f, 2f, RespiroColors.CollarEdge)

        // Plates: width and height grow with weight; squeeze widths if they would overrun the sleeve.
        val gap = 2f
        val shapes = perSide.map { w ->
            val f = (w.toFloat() / maxPlate).coerceIn(0f, 1f).pow(0.8f)
            Pair(8f + 12f * f, 52f + 78f * f)
        }
        val needed = shapes.sumOf { it.first.toDouble() }.toFloat() + gap * (shapes.size + 1)
        val squeeze = (80f / needed).coerceAtMost(1f)
        var left = 88f - gap * squeeze
        var right = 222f + gap * squeeze
        shapes.forEachIndexed { i, (w0, h) ->
            val w = w0 * squeeze
            val y = 70f - h / 2
            val a = arrival(i)
            if (a > 0f) {
                // Slide in from 26 units further out along the sleeve while fading up.
                val travel = (1f - a) * 26f
                drawPlate(this, colors[i].copy(alpha = a), left - w - travel, y, w, h, ox, oy, s, a)
                drawPlate(this, colors[i].copy(alpha = a), right + travel, y, w, h, ox, oy, s, a)
            }
            left -= w + gap * squeeze
            right += w + gap * squeeze
        }
    }
}

/** Remembers the last plate list so a change can tell which plates are new. */
private class PlateHistory {
    private var last = emptyList<Long>()

    fun firstNewIndex(now: List<Long>): Int =
        last.zip(now).takeWhile { (a, b) -> a == b }.size.also { last = now }
}

private const val PLATE_SLIDE_MS = 360
private const val PLATE_STAGGER_MS = 70

private fun drawPlate(
    scope: DrawScope, color: Color, x: Float, y: Float, w: Float, h: Float, ox: Float, oy: Float, s: Float, alpha: Float = 1f,
) {
    val tl = Offset(ox + x * s, oy + y * s)
    val sz = Size(w * s, h * s)
    scope.drawRoundRect(color, tl, sz, CornerRadius(3f * s))
    scope.drawRoundRect(RespiroColors.Card.copy(alpha = alpha), tl, sz, CornerRadius(3f * s), style = Stroke(1.5f * s))
}

/** Competition colours (IWF for kg). Other sizes take chalk, as on the token board. */
private fun plateColor(centi: Long, unit: WeightUnit): Color {
    val units = Weights.toUnits(centi)
    return when (unit) {
        WeightUnit.KG -> when (units) {
            25.0, 2.5 -> RespiroColors.PlateRed
            20.0, 2.0 -> RespiroColors.PlateBlue
            15.0, 1.5 -> RespiroColors.PlateYellow
            10.0, 1.0 -> RespiroColors.PlateGreen
            else -> RespiroColors.PlateWhite
        }
        WeightUnit.LB -> when (units) {
            55.0 -> RespiroColors.PlateRed
            45.0 -> RespiroColors.PlateBlue
            35.0 -> RespiroColors.PlateYellow
            25.0 -> RespiroColors.PlateGreen
            else -> RespiroColors.PlateWhite
        }
    }
}
