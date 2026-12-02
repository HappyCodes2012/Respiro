package com.happy.codes.respiro.ui.onerm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.data.UserSettings
import com.happy.codes.respiro.domain.OneRepMax
import com.happy.codes.respiro.domain.OneRmFormula
import com.happy.codes.respiro.domain.Weights
import com.happy.codes.respiro.ui.unitLabel
import com.happy.codes.respiro.ui.weightText

@Composable
fun OneRmScreen(modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val unit = settings.unit

    var weightInput by rememberSaveable { mutableStateOf("") }
    var repsInput by rememberSaveable { mutableStateOf("") }
    val weight = Weights.parse(weightInput)?.let(Weights::toUnits)
    val reps = repsInput.toIntOrNull()
    val weightError = weightInput.isNotBlank() && (weight == null || weight <= 0.0)
    val repsError = repsInput.isNotBlank() && (reps == null || reps !in 1..OneRepMax.MAX_REPS)
    val estimate = if (weight != null && reps != null) OneRepMax.estimate(weight, reps) else null

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = weightInput,
                onValueChange = { weightInput = it.take(9) },
                label = { Text(stringResource(R.string.orm_weight_label)) },
                suffix = { Text(unitLabel(unit)) },
                singleLine = true,
                isError = weightError,
                supportingText = if (weightError) {
                    { Text(stringResource(R.string.plates_invalid)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.weight(1.4f),
            )
            OutlinedTextField(
                value = repsInput,
                onValueChange = { repsInput = it.filter(Char::isDigit).take(2) },
                label = { Text(stringResource(R.string.orm_reps_label)) },
                singleLine = true,
                isError = repsError,
                supportingText = if (repsError) {
                    { Text(stringResource(R.string.orm_reps_invalid, OneRepMax.MAX_REPS)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                modifier = Modifier.weight(1f),
            )
        }

        if (estimate == null) {
            Text(stringResource(R.string.orm_hint), style = MaterialTheme.typography.bodyLarge)
            return@Column
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.orm_estimated), style = MaterialTheme.typography.labelLarge)
                Text(
                    weightText(estimate.average, unit),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (!estimate.reliable) {
                    Text(
                        stringResource(R.string.orm_unreliable, OneRepMax.RELIABLE_MAX_REPS),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        Text(stringResource(R.string.orm_formulas), style = MaterialTheme.typography.titleMedium)
        OneRmFormula.entries.forEach { formula ->
            ValueRow(stringResource(formula.label()), weightText(estimate.byFormula.getValue(formula), unit))
        }

        HorizontalDivider()

        Text(stringResource(R.string.orm_percent_table), style = MaterialTheme.typography.titleMedium)
        OneRepMax.percentTable(estimate.average).forEach { row ->
            ValueRow(stringResource(R.string.percent_value, row.percent), weightText(row.weight, unit))
        }
    }
}

private fun OneRmFormula.label(): Int = when (this) {
    OneRmFormula.EPLEY -> R.string.orm_epley
    OneRmFormula.BRZYCKI -> R.string.orm_brzycki
    OneRmFormula.LOMBARDI -> R.string.orm_lombardi
}

@Composable
private fun ValueRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}
