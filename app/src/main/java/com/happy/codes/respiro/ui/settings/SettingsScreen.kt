package com.happy.codes.respiro.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.BuildConfig
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.data.Defaults
import com.happy.codes.respiro.data.UserSettings
import com.happy.codes.respiro.domain.PlateStock
import com.happy.codes.respiro.domain.RestTimer
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.domain.Weights
import com.happy.codes.respiro.timer.TimerNotifications
import com.happy.codes.respiro.ui.Format
import com.happy.codes.respiro.ui.currentLocale
import com.happy.codes.respiro.ui.unitLabel
import com.happy.codes.respiro.ui.weightText
import kotlinx.coroutines.launch

private const val MAX_PAIRS = 20

@Composable
fun SettingsScreen(onOpenPaywall: () -> Unit, modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    val loaded by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val settings = loaded ?: return
    val isPro by container.billing.isPro.collectAsStateWithLifecycle()
    val debugPro by container.billing.debugPro.collectAsStateWithLifecycle()
    val privacyRequired by container.ads.privacyOptionsRequired.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val context = LocalContext.current

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Units & bar
        SectionTitle(stringResource(R.string.settings_units))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeightUnit.entries.forEach { unit ->
                FilterChip(
                    selected = settings.unit == unit,
                    onClick = { scope.launch { container.settings.setUnit(unit) } },
                    label = { Text(unitLabel(unit)) },
                )
            }
        }
        Text(
            stringResource(R.string.settings_units_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BarWeightField(settings) { centi -> scope.launch { container.settings.setBarWeight(centi) } }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        // Timer
        SectionTitle(stringResource(R.string.settings_timer))
        SwitchRow(stringResource(R.string.settings_keep_screen_on), settings.keepScreenOn) {
            scope.launch { container.settings.setKeepScreenOn(it) }
        }
        TextButton(onClick = {
            context.startActivity(
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, TimerNotifications.CHANNEL_DONE),
            )
        }) { Text(stringResource(R.string.settings_alert_sound)) }

        SectionTitle(stringResource(R.string.settings_presets), pro = !isPro)
        if (isPro) {
            PresetsEditor(settings.customPresetsSec) { scope.launch { container.settings.setPresets(it) } }
        } else {
            LockedRow(onOpenPaywall)
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        // Plates
        SectionTitle(stringResource(R.string.settings_plates), pro = !isPro)
        if (isPro) {
            PlatesEditor(
                settings = settings,
                onChange = { scope.launch { container.settings.setPlates(it) } },
                onReset = { scope.launch { container.settings.resetPlates() } },
            )
        } else {
            LockedRow(onOpenPaywall)
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        // Language
        SectionTitle(stringResource(R.string.settings_language))
        LanguagePicker()

        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        // Pro
        SectionTitle(stringResource(R.string.settings_pro))
        if (isPro) {
            Text(stringResource(R.string.settings_pro_active), style = MaterialTheme.typography.bodyLarge)
        } else {
            Button(onClick = onOpenPaywall) { Text(stringResource(R.string.settings_get_pro)) }
        }
        TextButton(onClick = { scope.launch { container.billing.refresh(userInitiated = true) } }) {
            Text(stringResource(R.string.settings_restore))
        }
        if (privacyRequired && activity != null) {
            TextButton(onClick = { container.ads.showPrivacyOptions(activity) }) {
                Text(stringResource(R.string.settings_privacy))
            }
        }
        if (BuildConfig.DEBUG) {
            SwitchRow(stringResource(R.string.settings_debug_pro), debugPro) { container.billing.setDebugPro(it) }
        }

        Text(
            stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}

@Composable
private fun SectionTitle(text: String, pro: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        if (pro) ProBadge()
    }
}

@Composable
private fun ProBadge() {
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.small) {
        Text(
            stringResource(R.string.pro_badge),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun LockedRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(R.drawable.ic_lock), contentDescription = null, modifier = Modifier.size(20.dp))
        Text(stringResource(R.string.settings_pro_locked), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun BarWeightField(settings: UserSettings, onValid: (Long) -> Unit) {
    val locale = currentLocale()
    var text by rememberSaveable(settings.unit) { mutableStateOf(Format.centi(settings.barWeight, locale)) }
    val parsed = Weights.parse(text)
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it.take(7)
            Weights.parse(it)?.takeIf { v -> v > 0 }?.let(onValid)
        },
        label = { Text(stringResource(R.string.settings_bar_weight)) },
        suffix = { Text(unitLabel(settings.unit)) },
        singleLine = true,
        isError = parsed == null || parsed <= 0,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetsEditor(presets: List<Int>, onChange: (List<Int>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.forEach { sec ->
            val label = Format.duration(sec * 1000L)
            val removeCd = stringResource(R.string.settings_remove_cd, label)
            InputChip(
                selected = false,
                enabled = presets.size > 1,
                onClick = { onChange(presets - sec) },
                label = { Text(label) },
                trailingIcon = {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier.semantics { contentDescription = removeCd },
            )
        }
    }
    var input by rememberSaveable { mutableStateOf("") }
    val seconds = input.toIntOrNull()
    val minSec = (RestTimer.MIN_DURATION_MS / 1000).toInt()
    val maxSec = (RestTimer.MAX_DURATION_MS / 1000).toInt()
    val valid = seconds != null && seconds in minSec..maxSec && seconds !in presets && presets.size < Defaults.MAX_PRESETS
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.filter(Char::isDigit).take(4) },
            label = { Text(stringResource(R.string.settings_presets_add_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        Button(
            enabled = valid,
            onClick = {
                onChange(presets + seconds!!)
                input = ""
            },
        ) { Text(stringResource(R.string.settings_add)) }
    }
}

@Composable
private fun PlatesEditor(settings: UserSettings, onChange: (List<PlateStock>) -> Unit, onReset: () -> Unit) {
    val plates = settings.plates
    plates.forEach { plate ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                weightText(plate.weight, settings.unit),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            val fewerCd = stringResource(R.string.settings_fewer_pairs_cd)
            val moreCd = stringResource(R.string.settings_more_pairs_cd)
            IconButton(
                enabled = plate.pairs > 0,
                onClick = { onChange(plates.map { if (it == plate) it.copy(pairs = it.pairs - 1) else it }) },
                modifier = Modifier.semantics { contentDescription = fewerCd },
            ) { Text("−", style = MaterialTheme.typography.titleLarge) }
            Text(pluralStringResource(R.plurals.settings_pairs, plate.pairs, plate.pairs))
            IconButton(
                enabled = plate.pairs < MAX_PAIRS,
                onClick = { onChange(plates.map { if (it == plate) it.copy(pairs = it.pairs + 1) else it }) },
                modifier = Modifier.semantics { contentDescription = moreCd },
            ) { Text("+", style = MaterialTheme.typography.titleLarge) }
            IconButton(onClick = { onChange(plates - plate) }) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.settings_remove_cd, weightText(plate.weight, settings.unit)),
                )
            }
        }
    }
    var input by rememberSaveable { mutableStateOf("") }
    val weight = Weights.parse(input)?.takeIf { it > 0 && plates.none { p -> p.weight == it } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.take(7) },
            label = { Text(stringResource(R.string.settings_plate_weight_label)) },
            suffix = { Text(unitLabel(settings.unit)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        Button(
            enabled = weight != null,
            onClick = {
                onChange(plates + PlateStock(weight!!, 2))
                input = ""
            },
        ) { Text(stringResource(R.string.settings_add)) }
    }
    TextButton(onClick = onReset) { Text(stringResource(R.string.settings_plates_reset)) }
}

@Composable
private fun LanguagePicker() {
    val current = remember { AppCompatDelegate.getApplicationLocales().get(0)?.language.orEmpty() }
    val options = listOf(
        "" to stringResource(R.string.settings_language_system),
        "en" to stringResource(R.string.language_english),
        "es" to stringResource(R.string.language_spanish),
    )
    Column(Modifier.selectableGroup()) {
        options.forEach { (tag, label) ->
            val selected = current == tag
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = {
                            // AppCompat persists this and recreates the activity in the new language.
                            AppCompatDelegate.setApplicationLocales(
                                if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag),
                            )
                        },
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected = selected, onClick = null)
                Text(label, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
