package com.happy.codes.respiro.ui.plates

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.data.UserSettings
import com.happy.codes.respiro.domain.PlateCalculator
import com.happy.codes.respiro.domain.PlateResult
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.domain.Weights
import com.happy.codes.respiro.ui.Format
import com.happy.codes.respiro.ui.currentLocale
import com.happy.codes.respiro.ui.unitLabel
import com.happy.codes.respiro.ui.weightText

@Composable
fun PlatesScreen(modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val isPro by container.billing.isPro.collectAsStateWithLifecycle()
    val locale = currentLocale()

    var input by rememberSaveable { mutableStateOf("") }
    val target = Weights.parse(input)
    val plates = settings.platesFor(isPro)
    val result = remember(target, settings.barWeight, plates) {
        target?.let { PlateCalculator.calculate(it, settings.barWeight, plates) }
    }
    // One step = the smallest plate on both sides.
    val step = (plates.filter { it.pairs > 0 }.minOfOrNull { it.weight } ?: Weights.fromUnits(1.25)) * 2
    val stepText = weightText(step, settings.unit)

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val decreaseCd = stringResource(R.string.plates_decrease_cd, stepText)
            val increaseCd = stringResource(R.string.plates_increase_cd, stepText)
            OutlinedButton(
                onClick = {
                    val next = ((target ?: settings.barWeight) - step).coerceAtLeast(settings.barWeight)
                    input = Format.centi(next, locale)
                },
                modifier = Modifier.semantics { contentDescription = decreaseCd },
            ) { Text("−") }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(9) },
                label = { Text(stringResource(R.string.plates_target_label)) },
                suffix = { Text(unitLabel(settings.unit)) },
                singleLine = true,
                isError = input.isNotBlank() && target == null,
                supportingText = {
                    if (input.isNotBlank() && target == null) {
                        Text(stringResource(R.string.plates_invalid))
                    } else {
                        Text(stringResource(R.string.plates_bar, weightText(settings.barWeight, settings.unit)))
                    }
                },
                textStyle = MaterialTheme.typography.headlineSmall,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = {
                    val next = (target ?: settings.barWeight) + step
                    input = Format.centi(next.coerceAtMost(Weights.MAX_INPUT_UNITS * Weights.SCALE), locale)
                },
                modifier = Modifier.semantics { contentDescription = increaseCd },
            ) { Text("+") }
        }

        when (result) {
            null -> Text(stringResource(R.string.plates_hint), style = MaterialTheme.typography.bodyLarge)
            is PlateResult.BelowBar -> Text(
                stringResource(R.string.plates_below_bar, weightText(result.bar, settings.unit)),
                color = MaterialTheme.colorScheme.error,
            )
            is PlateResult.Loaded -> LoadedPlates(result, settings.unit, plates.maxOfOrNull { it.weight } ?: 1L)
        }
    }
}

@Composable
private fun LoadedPlates(result: PlateResult.Loaded, unit: WeightUnit, maxPlate: Long) {
    val locale = currentLocale()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (result.perSide.isEmpty()) {
                Text(stringResource(R.string.plates_bar_only), style = MaterialTheme.typography.titleMedium)
            } else {
                val listText = result.perSide.joinToString(" · ") { Format.centi(it, locale) }
                val drawingCd = stringResource(R.string.plates_drawing_cd, listText)
                BarbellDrawing(
                    perSide = result.perSide,
                    maxPlate = maxPlate,
                    unit = unit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .semantics { contentDescription = drawingCd },
                )
                Text(stringResource(R.string.plates_per_side), style = MaterialTheme.typography.labelLarge)
                Text(listText, style = MaterialTheme.typography.headlineSmall)
                Text(
                    pluralStringResource(R.plurals.plates_count, result.perSide.size, result.perSide.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(stringResource(R.string.plates_total, weightText(result.total, unit)), style = MaterialTheme.typography.titleMedium)
            if (!result.exact) {
                Text(
                    stringResource(R.string.plates_remainder, weightText(result.total, unit), weightText(result.remainder, unit)),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** Symmetric barbell: heaviest plates next to the collars, height scaled by plate weight. */
@Composable
private fun BarbellDrawing(perSide: List<Long>, maxPlate: Long, unit: WeightUnit, modifier: Modifier = Modifier) {
    val barColor = MaterialTheme.colorScheme.outline
    val fallback = MaterialTheme.colorScheme.secondary
    val colors = perSide.map { plateColor(it, unit) ?: fallback }
    Canvas(modifier) {
        val cx = size.width / 2
        val cy = size.height / 2
        val shaft = 8.dp.toPx()
        val collarW = 6.dp.toPx()
        val gap = 2.dp.toPx()
        val inner = size.width * 0.12f

        drawRoundRect(barColor, Offset(0f, cy - shaft / 2), Size(size.width, shaft), CornerRadius(shaft / 2))
        val collarH = size.height * 0.3f
        drawRect(barColor, Offset(cx + inner, cy - collarH / 2), Size(collarW, collarH))
        drawRect(barColor, Offset(cx - inner - collarW, cy - collarH / 2), Size(collarW, collarH))

        val available = size.width / 2 - inner - collarW
        val n = perSide.size
        val plateW = ((available - gap * n) / n).coerceAtMost(28.dp.toPx())
        perSide.forEachIndexed { i, w ->
            val h = size.height * (0.35f + 0.65f * (w.toFloat() / maxPlate))
            val offset = inner + collarW + gap + i * (plateW + gap)
            val radius = CornerRadius(3.dp.toPx())
            drawRoundRect(colors[i], Offset(cx + offset, cy - h / 2), Size(plateW, h), radius)
            drawRoundRect(colors[i], Offset(cx - offset - plateW, cy - h / 2), Size(plateW, h), radius)
        }
    }
}

/** Standard competition colours (IWF for kg); null means "use the theme colour". */
private fun plateColor(centi: Long, unit: WeightUnit): Color? {
    val red = Color(0xFFD32F2F)
    val blue = Color(0xFF1976D2)
    val yellow = Color(0xFFFBC02D)
    val green = Color(0xFF388E3C)
    val white = Color(0xFFCFD8DC)
    val units = Weights.toUnits(centi)
    return when (unit) {
        WeightUnit.KG -> when (units) {
            25.0, 2.5 -> red
            20.0, 2.0 -> blue
            15.0, 1.5 -> yellow
            10.0, 1.0 -> green
            5.0, 0.5 -> white
            else -> null
        }
        WeightUnit.LB -> when (units) {
            55.0 -> red
            45.0 -> blue
            35.0 -> yellow
            25.0 -> green
            10.0 -> white
            else -> null
        }
    }
}
