package com.happy.codes.respiro.feature.plates

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.Weights
import com.happy.codes.respiro.core.ui.Format
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroMotion
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import kotlin.math.pow

/** How plates are coloured: the free training set, or the IPF competition set (Pro, kg only). */
data class PlatePalette(val unit: WeightUnit, val competition: Boolean)

/** Fill for a plate. Training: the four big plates in colour, the rest white. Competition adds black 2.5 and chrome change plates. */
fun plateColor(centi: Long, palette: PlatePalette): Color {
    val units = Weights.toUnits(centi)
    if (palette.unit == WeightUnit.LB) {
        return when (units) {
            55.0 -> RespiroColors.PlateRed
            45.0 -> RespiroColors.PlateBlue
            35.0 -> RespiroColors.PlateYellow
            25.0 -> RespiroColors.PlateGreen
            else -> RespiroColors.PlateWhite
        }
    }
    return when {
        units == 25.0 -> RespiroColors.PlateRed
        units == 20.0 -> RespiroColors.PlateBlue
        units == 15.0 -> RespiroColors.PlateYellow
        units == 10.0 -> RespiroColors.PlateGreen
        palette.competition && units == 2.5 -> RespiroColors.PlateBlack
        palette.competition && units < 2.5 -> RespiroColors.PlateChrome
        else -> RespiroColors.PlateWhite
    }
}

/** The black plate is almost the card colour, so it gets a light edge (3:1); the rest get the card colour as a gap. */
private fun plateEdge(color: Color): Color =
    if (color == RespiroColors.PlateBlack) RespiroColors.PlateBlackEdge else RespiroColors.Card

/** Coloured dot used in plate chips and tray buttons. */
@Composable
fun PlateDot(centi: Long, palette: PlatePalette, size: Dp = 12.dp) {
    val color = plateColor(centi, palette)
    Box(
        Modifier
            .size(size)
            .background(color, CircleShape)
            .then(if (color == RespiroColors.PlateBlack) Modifier.border(1.dp, RespiroColors.PlateBlackEdge, CircleShape) else Modifier),
    )
}

/** Per-side plate chip from the result card: dot plus weight. */
@Composable
fun PlateChip(centi: Long, palette: PlatePalette, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(44.dp)
            .background(RespiroColors.Inset, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PlateDot(centi, palette)
        Text(
            Format.centi(centi, currentLocale()),
            style = RespiroType.Numeral.copy(fontSize = 25.sp),
            color = RespiroColors.Chalk,
        )
    }
}

/** "+25" / "−15" chip from the session plan. */
@Composable
fun PlateDeltaChip(centi: Long, add: Boolean, large: Boolean = false) {
    val sign = if (add) "+" else "−"
    Box(
        Modifier
            .height(26.dp)
            .background(if (add) RespiroColors.OnAccentMuted else RespiroColors.ErrorTrack, RoundedCornerShape(13.dp))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            sign + Format.centi(centi, currentLocale()),
            style = RespiroType.NumeralSmall.copy(fontSize = if (large) 17.sp else 15.sp, lineHeight = 17.sp),
            color = if (add) RespiroColors.Accent else RespiroColors.Error,
        )
    }
}

/**
 * Side-on barbell drawn in the design's 310 × 140 viewbox: sleeves, shaft, inner collars, then
 * plates stacked outward, heaviest innermost, and competition collars outside the last plate.
 * [onPlateTap] receives the index in [perSide] of a tapped plate (either side).
 */
@Composable
fun BarbellDrawing(
    perSide: List<Long>,
    maxPlate: Long,
    palette: PlatePalette,
    modifier: Modifier = Modifier,
    collars: Boolean = false,
    onPlateTap: ((Int) -> Unit)? = null,
) {
    val colors = perSide.map { plateColor(it, palette) }
    // Plates that were already on the bar stay; only the newly added ones slide on from the sleeve end.
    val history = remember { PlateHistory() }
    val firstNew = remember(perSide) { history.firstNewIndex(perSide) }
    val reveal = remember(perSide) { Animatable(if (perSide.size > firstNew) 0f else 1f) }
    LaunchedEffect(reveal) {
        val added = perSide.size - firstNew
        if (added > 0) reveal.animateTo(1f, tween(PLATE_SLIDE_MS + PLATE_STAGGER_MS * (added - 1), easing = RespiroMotion.Emphasized))
    }
    val tap = rememberUpdatedState(onPlateTap)
    val layout = remember(perSide, maxPlate) { BarLayout.of(perSide, maxPlate) }
    val tapModifier = if (onPlateTap == null) Modifier else Modifier.pointerInput(layout) {
        detectTapGestures { pos ->
            val s = minOf(size.width / 310f, size.height / 140f)
            val ox = (size.width - 310f * s) / 2
            val oy = (size.height - 140f * s) / 2
            layout.hit((pos.x - ox) / s, (pos.y - oy) / s)?.let { tap.value?.invoke(it) }
        }
    }
    Canvas(modifier.then(tapModifier)) {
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

        // Sleeves, shaft, inner collars.
        rect(RespiroColors.Sleeve, 4f, 63f, 94f, 14f, 3f)
        rect(RespiroColors.Sleeve, 212f, 63f, 94f, 14f, 3f)
        rect(RespiroColors.Shaft, 98f, 66f, 114f, 8f, 0f)
        rect(RespiroColors.Collar, 88f, 53f, 8f, 34f, 2f, RespiroColors.CollarEdge)
        rect(RespiroColors.Collar, 214f, 53f, 8f, 34f, 2f, RespiroColors.CollarEdge)

        layout.plates.forEachIndexed { i, p ->
            val a = arrival(i)
            if (a > 0f) {
                // Slide in from 26 units further out along the sleeve while fading up.
                val travel = (1f - a) * 26f
                val fill = colors[i].copy(alpha = a)
                val edge = plateEdge(colors[i]).copy(alpha = a)
                drawPlate(this, fill, edge, p.left - travel, p.y, p.w, p.h, ox, oy, s)
                drawPlate(this, fill, edge, p.right + travel, p.y, p.w, p.h, ox, oy, s)
            }
        }

        if (collars) {
            // Competition collar: chrome block with two grip lines, just outside the last plate.
            for (x in listOf(layout.outerLeft - 9f, layout.outerRight)) {
                rect(RespiroColors.PlateChrome, x, 50f, 9f, 40f, 2.5f, RespiroColors.Card)
                for (line in listOf(3f, 6f)) {
                    drawLine(RespiroColors.Shaft, Offset(ox + (x + line) * s, oy + 56f * s), Offset(ox + (x + line) * s, oy + 84f * s), 1f * s)
                }
            }
        }
    }
}

/** Plate geometry in viewbox units, shared by drawing and hit-testing. */
private class BarLayout(val plates: List<PlateRect>, val outerLeft: Float, val outerRight: Float) {
    class PlateRect(val left: Float, val right: Float, val y: Float, val w: Float, val h: Float)

    /** Index of the plate under (x, y), with 2 units of slack so thin plates are still easy to hit. */
    fun hit(x: Float, y: Float): Int? = plates.indexOfFirst { p ->
        y in p.y..(p.y + p.h) && (x in (p.left - 2f)..(p.left + p.w + 2f) || x in (p.right - 2f)..(p.right + p.w + 2f))
    }.takeIf { it >= 0 }

    companion object {
        fun of(perSide: List<Long>, maxPlate: Long): BarLayout {
            // Width and height grow with weight; squeeze widths so plates and a collar fit the sleeve.
            val gap = 2f
            val shapes = perSide.map { w ->
                val f = (w.toFloat() / maxPlate.coerceAtLeast(1)).coerceIn(0f, 1f).pow(0.8f)
                Pair(8f + 12f * f, 52f + 78f * f)
            }
            val needed = shapes.sumOf { it.first.toDouble() }.toFloat() + gap * (shapes.size + 1)
            val squeeze = (72f / needed).coerceAtMost(1f)
            var left = 88f - gap * squeeze
            var right = 222f + gap * squeeze
            val rects = shapes.map { (w0, h) ->
                val w = w0 * squeeze
                PlateRect(left - w, right, 70f - h / 2, w, h).also {
                    left -= w + gap * squeeze
                    right += w + gap * squeeze
                }
            }
            return BarLayout(rects, left, right)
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
    scope: DrawScope, color: Color, edge: Color, x: Float, y: Float, w: Float, h: Float, ox: Float, oy: Float, s: Float,
) {
    val tl = Offset(ox + x * s, oy + y * s)
    val sz = Size(w * s, h * s)
    scope.drawRoundRect(color, tl, sz, CornerRadius(3f * s))
    scope.drawRoundRect(edge, tl, sz, CornerRadius(3f * s), style = Stroke(1.5f * s))
}
