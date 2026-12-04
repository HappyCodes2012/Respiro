package com.happy.codes.respiro.feature.log

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.core.domain.ChartPoint
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.LogEntry
import com.happy.codes.respiro.core.domain.LogStats
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.designsystem.component.RespiroCard
import com.happy.codes.respiro.core.designsystem.component.SectionLabel
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.designsystem.theme.Barlow
import com.happy.codes.respiro.core.designsystem.theme.BarlowCondensed
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroMotion
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.designsystem.theme.rememberReduceMotion
import com.happy.codes.respiro.core.ui.e1rmText
import com.happy.codes.respiro.core.ui.formatE1rm
import com.happy.codes.respiro.core.ui.liftLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.floor

/** Chart window: days back from today, or everything. */
private enum class Range(val label: Int, val days: Long?) {
    M1(R.string.log_range_1m, 30),
    M3(R.string.log_range_3m, 91),
    M6(R.string.log_range_6m, 182),
    Y1(R.string.log_range_1y, 365),
    ALL(R.string.log_range_all, null),
}

/** Progress page (free): estimated max over time for the picked lift. */
@Composable
fun ProgressPage(lift: Lift, entries: List<LogEntry>, unit: WeightUnit, today: Long, below: @Composable () -> Unit = {}) {
    var range by rememberSaveable { mutableStateOf(Range.M6) }
    val from = range.days?.let { today - it } ?: Long.MIN_VALUE
    val points = remember(entries, unit, from) { LogStats.chart(entries, unit, from) }
    val locale = currentLocale()
    val name = liftLabel(lift)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(stringResource(R.string.log_progress_title, name), modifier = Modifier.weight(1f))
                if (points.size >= 2) {
                    val change = points.last().e1rm - points.first().e1rm
                    val span = (points.last().day - points.first().day).toInt()
                    val sign = if (change >= 0) "+" else "−"
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (change > 0) Icon(painterResource(DesignR.drawable.ic_trend_up), contentDescription = null, tint = RespiroColors.Accent, modifier = Modifier.size(16.dp))
                        Text(
                            pluralStringResource(R.plurals.log_change_days, span, sign + e1rmText(kotlin.math.abs(change), unit), span),
                            style = RespiroType.NumeralSmall.copy(fontSize = 18.sp),
                            color = if (change >= 0) RespiroColors.Accent else RespiroColors.Muted,
                        )
                    }
                }
            }
            RangeChips(range, onSelect = { range = it })
            if (points.size < 2) {
                Text(
                    stringResource(R.string.log_progress_empty, name.lowercase(locale)),
                    style = RespiroType.Caption,
                    color = RespiroColors.Muted,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                val cd = stringResource(
                    R.string.log_chart_cd,
                    name,
                    e1rmText(points.first().e1rm, unit),
                    e1rmText(points.last().e1rm, unit),
                )
                E1rmChart(
                    points,
                    Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .semantics { contentDescription = cd },
                )
            }
        }
        below()
    }
}

@Composable
private fun RangeChips(selected: Range, onSelect: (Range) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Range.entries.forEach { r ->
            val on = r == selected
            val border by animateColorAsState(if (on) RespiroColors.Accent else Color.Transparent, RespiroMotion.eased(), label = "rangeBorder")
            val text by animateColorAsState(if (on) RespiroColors.Accent else RespiroColors.Chalk, RespiroMotion.eased(), label = "rangeText")
            val shape = RoundedCornerShape(16.dp)
            Box(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(shape)
                    .background(if (on) RespiroColors.Card else RespiroColors.Chip)
                    .border(2.dp, border, shape)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(r) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(r.label), style = RespiroType.NumeralSmall.copy(fontSize = 18.sp), color = text)
            }
        }
    }
}

/**
 * Line of best e1RM per training day: dashed grid with four round ticks, a lime line over a
 * fading fill, and the latest point highlighted with its value. Draws left to right in 600 ms.
 */
@Composable
private fun E1rmChart(points: List<ChartPoint>, modifier: Modifier = Modifier) {
    val locale = currentLocale()
    val measurer = rememberTextMeasurer()
    val reduceMotion = rememberReduceMotion()
    val draw = remember(points) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(points) { if (!reduceMotion) draw.animateTo(1f, tween(600, easing = RespiroMotion.Emphasized)) }

    val ticks = remember(points) { niceTicks(points.minOf { it.e1rm }, points.maxOf { it.e1rm }) }
    val axisStyle = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = RespiroColors.Dim)
    val valueStyle = TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = RespiroColors.Chalk)
    val firstDay = points.first().day
    val lastDay = points.last().day
    val span = (lastDay - firstDay).coerceAtLeast(1)
    val labelFormat = DateTimeFormatter.ofPattern(if (span > 120) "MMM" else "d MMM", locale)

    Canvas(modifier) {
        val left = 34.dp.toPx()
        val right = size.width - 12.dp.toPx()
        val top = 20.dp.toPx()
        val bottom = size.height - 22.dp.toPx()
        val lo = ticks.first()
        val hi = ticks.last()
        fun x(day: Long) = left + (right - left) * (day - firstDay) / span.toFloat()
        fun y(v: Double) = (bottom - (bottom - top) * ((v - lo) / (hi - lo))).toFloat()

        ticks.forEach { t ->
            val ty = y(t)
            drawLine(RespiroColors.Divider, Offset(left, ty), Offset(right, ty), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx())))
            val label = measurer.measure(formatE1rm(t, locale), axisStyle)
            drawText(label, topLeft = Offset(left - 8.dp.toPx() - label.size.width, ty - label.size.height / 2))
        }

        // Up to five date labels spread across the points. Placed from the newest backwards so the
        // latest date always shows, and any label that would touch its right-hand neighbour is skipped.
        val step = ((points.size - 1) / 4).coerceAtLeast(1)
        val gap = 8.dp.toPx()
        var nextLeft = Float.MAX_VALUE
        points.indices.filter { it % step == 0 || it == points.lastIndex }.distinct().reversed().forEach { i ->
            val p = points[i]
            val label = measurer.measure(labelFormat.format(LocalDate.ofEpochDay(p.day)), axisStyle)
            val lx = (x(p.day) - label.size.width / 2).coerceIn(left - gap, size.width - label.size.width.toFloat())
            if (lx + label.size.width + gap <= nextLeft) {
                drawText(label, topLeft = Offset(lx, bottom + 6.dp.toPx()))
                nextLeft = lx
            }
        }

        val line = Path()
        points.forEachIndexed { i, p -> if (i == 0) line.moveTo(x(p.day), y(p.e1rm)) else line.lineTo(x(p.day), y(p.e1rm)) }
        val fill = Path().apply {
            addPath(line)
            lineTo(x(lastDay), bottom)
            lineTo(x(firstDay), bottom)
            close()
        }
        val revealX = left + (right - left) * draw.value + 8.dp.toPx()
        clipRect(right = revealX) {
            drawPath(fill, Brush.verticalGradient(listOf(RespiroColors.Accent.copy(alpha = 0.22f), Color.Transparent), startY = top, endY = bottom))
            drawPath(line, RespiroColors.Accent, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Point markers only while they stay readable; a dense line reads better bare.
            if (points.size <= MAX_MARKED_POINTS) points.dropLast(1).forEach { p ->
                val c = Offset(x(p.day), y(p.e1rm))
                drawCircle(RespiroColors.Card, 3.5.dp.toPx(), c)
                drawCircle(RespiroColors.Accent, 3.5.dp.toPx(), c, style = Stroke(2.dp.toPx()))
            }
        }
        if (draw.value >= 1f) {
            val last = points.last()
            val c = Offset(x(last.day), y(last.e1rm))
            drawCircle(RespiroColors.Accent.copy(alpha = 0.18f), 11.dp.toPx(), c)
            drawCircle(RespiroColors.Accent, 6.dp.toPx(), c)
            val value = measurer.measure(formatE1rm(last.e1rm, locale), valueStyle)
            drawText(value, topLeft = Offset((c.x - value.size.width - 2.dp.toPx()).coerceAtLeast(left), (c.y - value.size.height - 6.dp.toPx()).coerceAtLeast(0f)))
        }
    }
}

private const val MAX_MARKED_POINTS = 12

/**
 * Four evenly spaced round ticks covering [min]..[max]: the smallest round step whose four
 * ticks, starting at or below [min], reach [max].
 */
internal fun niceTicks(min: Double, max: Double): List<Double> {
    val steps = listOf(2.5, 5.0, 10.0, 20.0, 25.0, 50.0, 100.0, 200.0, 250.0, 500.0)
    for (step in steps) {
        val start = floor(min / step) * step
        if (start + 3 * step >= max) return (0..3).map { start + it * step }
    }
    val step = ceil((max - min) / 3 / 1000) * 1000
    val start = floor(min / step) * step
    return (0..3).map { start + it * step }
}
