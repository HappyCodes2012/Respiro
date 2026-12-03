package com.happy.codes.respiro.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.BuildConfig
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.ui.paywall.ProFeature
import com.happy.codes.respiro.data.Defaults
import com.happy.codes.respiro.data.UserSettings
import com.happy.codes.respiro.data.log.LogExport
import com.happy.codes.respiro.domain.PlateStock
import com.happy.codes.respiro.domain.RestTimer
import com.happy.codes.respiro.domain.WeightUnit
import com.happy.codes.respiro.domain.Weights
import com.happy.codes.respiro.timer.TimerNotifications
import com.happy.codes.respiro.ui.Format
import com.happy.codes.respiro.ui.components.GhostButton
import com.happy.codes.respiro.ui.components.Hairline
import com.happy.codes.respiro.ui.components.NumberInput
import com.happy.codes.respiro.ui.components.PillButton
import com.happy.codes.respiro.ui.components.ProBadge
import com.happy.codes.respiro.ui.components.RespiroCard
import com.happy.codes.respiro.ui.components.RespiroSwitch
import com.happy.codes.respiro.ui.components.SectionLabel
import com.happy.codes.respiro.ui.components.SegmentedToggle
import com.happy.codes.respiro.ui.components.caps
import com.happy.codes.respiro.ui.currentLocale
import com.happy.codes.respiro.ui.theme.RespiroColors
import com.happy.codes.respiro.ui.theme.RespiroDimens
import com.happy.codes.respiro.ui.theme.RespiroMotion
import com.happy.codes.respiro.ui.theme.RespiroType
import com.happy.codes.respiro.ui.unitLabel
import com.happy.codes.respiro.ui.weightText
import kotlinx.coroutines.launch

private const val MAX_PAIRS = 20

@Composable
fun SettingsScreen(
    onOpenPaywall: (ProFeature?) -> Unit,
    onOpenBars: () -> Unit,
    onOpenScheme: () -> Unit,
    onOpenLifts: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Group(stringResource(R.string.settings_units)) {
            RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                Row(Modifier.height(68.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_unit_label), style = RespiroType.Body, modifier = Modifier.weight(1f))
                    SegmentedToggle(
                        options = WeightUnit.entries.map { it to unitLabel(it) },
                        selected = settings.unit,
                        onSelect = { scope.launch { container.settings.setUnit(it) } },
                    )
                }
                Text(
                    stringResource(R.string.settings_units_note),
                    style = RespiroType.CaptionSmall,
                    color = RespiroColors.Muted,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                Hairline()
                BarWeightRow(settings) { centi -> scope.launch { container.settings.setBarWeight(centi) } }
            }
        }

        Group(stringResource(R.string.settings_timer)) {
            RespiroCard(Modifier.fillMaxWidth()) {
                SwitchRow(stringResource(R.string.settings_keep_screen_on), settings.keepScreenOn) {
                    scope.launch { container.settings.setKeepScreenOn(it) }
                }
                Hairline()
                LinkRow(stringResource(R.string.settings_alert_sound), R.drawable.ic_open_external) {
                    context.startActivity(
                        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .putExtra(Settings.EXTRA_CHANNEL_ID, TimerNotifications.CHANNEL_DONE),
                    )
                }
            }
        }

        Group(stringResource(R.string.settings_presets), pro = !isPro) {
            Crossfade(isPro, animationSpec = RespiroMotion.eased(), label = "presets") { pro ->
                if (pro) {
                    RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        PresetsEditor(settings.customPresetsSec) { scope.launch { container.settings.setPresets(it) } }
                    }
                } else {
                    LockedCard({ onOpenPaywall(ProFeature.PRESETS) }) { PresetsPreview() }
                }
            }
        }

        Group(stringResource(R.string.settings_plates), pro = !isPro) {
            Crossfade(isPro, animationSpec = RespiroMotion.eased(), label = "plates") { pro ->
                if (pro) {
                    RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 12.dp)) {
                        PlatesEditor(
                            settings = settings,
                            onChange = { scope.launch { container.settings.setPlates(it) } },
                            onReset = { scope.launch { container.settings.resetPlates() } },
                        )
                    }
                } else {
                    LockedCard({ onOpenPaywall(ProFeature.PLATES) }) { PlatesPreview() }
                }
            }
        }

        Group(stringResource(R.string.settings_plates_tools)) {
            RespiroCard(Modifier.fillMaxWidth()) {
                DetailSwitchRow(
                    label = stringResource(R.string.settings_collars),
                    note = stringResource(R.string.settings_collars_note, weightText(Defaults.collarPair(settings.unit) / 2, settings.unit)),
                    checked = settings.collars,
                ) { scope.launch { container.settings.setCollars(it) } }
                Hairline()
                if (isPro) {
                    DetailSwitchRow(
                        label = stringResource(R.string.settings_comp_colors),
                        note = stringResource(R.string.settings_comp_colors_note),
                        checked = settings.competitionColors,
                    ) { scope.launch { container.settings.setCompetitionColors(it) } }
                } else {
                    DetailLinkRow(stringResource(R.string.settings_comp_colors), stringResource(R.string.settings_comp_colors_note), pro = true, onClick = { onOpenPaywall(ProFeature.COMP_COLORS) })
                }
                Hairline()
                DetailLinkRow(
                    stringResource(R.string.settings_saved_bars),
                    stringResource(R.string.settings_saved_bars_note),
                    pro = !isPro,
                    onClick = if (isPro) onOpenBars else { { onOpenPaywall(ProFeature.SESSION_BARS) } },
                )
                Hairline()
                DetailLinkRow(
                    stringResource(R.string.settings_warmup),
                    stringResource(R.string.settings_warmup_note),
                    pro = !isPro,
                    onClick = if (isPro) onOpenScheme else { { onOpenPaywall(ProFeature.WARMUP) } },
                )
            }
        }

        Group(stringResource(R.string.settings_log_group)) {
            RespiroCard(Modifier.fillMaxWidth()) {
                DetailSwitchRow(
                    label = stringResource(R.string.settings_offer_log),
                    note = stringResource(R.string.settings_offer_log_note),
                    checked = settings.offerLogAfterRest,
                ) { scope.launch { container.settings.setOfferLogAfterRest(it) } }
                Hairline()
                DetailLinkRow(
                    stringResource(R.string.settings_custom_lifts),
                    stringResource(R.string.settings_custom_lifts_note),
                    pro = !isPro,
                    onClick = if (isPro) onOpenLifts else { { onOpenPaywall(ProFeature.LIFTS_CSV) } },
                )
                Hairline()
                DetailLinkRow(
                    stringResource(R.string.settings_export),
                    stringResource(R.string.settings_export_note),
                    pro = !isPro,
                    onClick = if (isPro) {
                        { scope.launch { LogExport.share(context, container.log) }; Unit }
                    } else {
                        { onOpenPaywall(ProFeature.LIFTS_CSV) }
                    },
                )
            }
        }

        Group(stringResource(R.string.settings_language)) {
            LanguagePicker()
        }

        Group(stringResource(R.string.settings_pro)) {
            Crossfade(isPro, animationSpec = RespiroMotion.eased(), label = "pro") { pro ->
                if (pro) {
                    RespiroCard(Modifier.fillMaxWidth(), color = RespiroColors.Accent, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)) {
                        Text(stringResource(R.string.settings_pro_active), style = RespiroType.Body, color = RespiroColors.Ground)
                    }
                } else {
                    PillButton(
                        onClick = { onOpenPaywall(null) },
                        containerColor = RespiroColors.Accent,
                        contentColor = RespiroColors.Ground,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(RespiroDimens.PrimaryButton),
                    ) {
                        Text(stringResource(R.string.settings_get_pro).caps(), style = RespiroType.ButtonSmall)
                    }
                }
            }
            RespiroCard(Modifier.fillMaxWidth()) {
                PlainRow(stringResource(R.string.settings_restore)) {
                    scope.launch { container.billing.refresh(userInitiated = true) }
                }
                if (privacyRequired && activity != null) {
                    Hairline()
                    PlainRow(stringResource(R.string.settings_privacy)) { container.ads.showPrivacyOptions(activity) }
                }
                if (BuildConfig.DEBUG) {
                    Hairline()
                    SwitchRow(stringResource(R.string.settings_debug_pro), debugPro) { container.billing.setDebugPro(it) }
                }
            }
        }

        Text(
            stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
            style = RespiroType.CaptionSmall,
            color = RespiroColors.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        )
    }
}

@Composable
private fun Group(title: String, pro: Boolean = false, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(title, pro = pro, modifier = Modifier.semantics { heading() })
        content()
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(label, style = RespiroType.Body, modifier = Modifier.weight(1f))
        RespiroSwitch(checked)
    }
}

/** Switch row with a second, quieter line under the label. */
@Composable
private fun DetailSwitchRow(label: String, note: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = RespiroType.Body)
            Text(note, style = RespiroType.CaptionSmall.copy(fontSize = 14.sp), color = RespiroColors.Muted)
        }
        RespiroSwitch(checked)
    }
}

/** Row that opens a screen (or the paywall), with a note and an optional PRO badge. */
@Composable
private fun DetailLinkRow(label: String, note: String, pro: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = RespiroType.Body)
            Text(note, style = RespiroType.CaptionSmall.copy(fontSize = 14.sp), color = RespiroColors.Muted)
        }
        if (pro) ProBadge(subtle = true)
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = RespiroColors.Muted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun LinkRow(label: String, icon: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, style = RespiroType.Body, modifier = Modifier.weight(1f))
        Icon(painterResource(icon), contentDescription = null, tint = RespiroColors.Muted, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PlainRow(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(label, style = RespiroType.Body)
    }
}

@Composable
private fun BarWeightRow(settings: UserSettings, onValid: (Long) -> Unit) {
    val locale = currentLocale()
    var text by rememberSaveable(settings.unit) { mutableStateOf(Format.centi(settings.barWeight, locale)) }
    val parsed = Weights.parse(text)
    val invalid = parsed == null || parsed <= 0
    val label = stringResource(R.string.settings_bar_weight)
    Row(Modifier.height(68.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = RespiroType.Body, modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier
                .width(132.dp)
                .height(48.dp)
                .background(RespiroColors.Inset, RoundedCornerShape(16.dp))
                .then(if (invalid) Modifier.border(2.dp, RespiroColors.Error, RoundedCornerShape(16.dp)) else Modifier)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            NumberInput(
                value = text,
                onValueChange = {
                    text = it.take(7)
                    Weights.parse(it)?.takeIf { v -> v > 0 }?.let(onValid)
                },
                style = RespiroType.Numeral.copy(fontSize = 26.sp, textAlign = TextAlign.End),
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = label },
            )
            Text(unitLabel(settings.unit), style = RespiroType.Body.copy(fontSize = 16.sp), color = RespiroColors.Muted)
        }
    }
}

/** Free users see the Pro feature greyed out behind a lock; the whole card opens the paywall. */
@Composable
private fun LockedCard(onClick: () -> Unit, preview: @Composable () -> Unit) {
    val label = stringResource(R.string.settings_pro_locked)
    RespiroCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        border = BorderStroke(1.5.dp, RespiroColors.AccentBorder),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(RespiroColors.Accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = RespiroColors.Ground, modifier = Modifier.size(22.dp))
            }
            Text(label, style = RespiroType.Body.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = RespiroColors.Muted, modifier = Modifier.size(22.dp))
        }
        Box(Modifier.alpha(0.5f).clearAndSetSemantics { }) { preview() }
    }
}

@Composable
private fun PresetsPreview() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Defaults.FREE_PRESETS_SEC.forEach { sec ->
            Box(
                Modifier
                    .height(40.dp)
                    .background(RespiroColors.Raised, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(Format.duration(sec * 1000L), style = RespiroType.Numeral.copy(fontSize = 20.sp))
            }
        }
    }
}

@Composable
private fun PlatesPreview() {
    val bars = listOf(
        Triple(14.dp, 44.dp, RespiroColors.PlateRed),
        Triple(12.dp, 40.dp, RespiroColors.PlateBlue),
        Triple(12.dp, 34.dp, RespiroColors.PlateYellow),
        Triple(10.dp, 28.dp, RespiroColors.PlateGreen),
        Triple(10.dp, 22.dp, RespiroColors.PlateWhite),
        Triple(8.dp, 16.dp, RespiroColors.Muted),
    )
    Row(Modifier.height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        bars.forEach { (w, h, c) -> Box(Modifier.size(w, h).background(c, RoundedCornerShape(3.dp))) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetsEditor(presets: List<Int>, onChange: (List<Int>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.forEach { sec ->
            val label = Format.duration(sec * 1000L)
            val removeCd = stringResource(R.string.settings_remove_cd, label)
            PillButton(
                onClick = { onChange(presets - sec) },
                enabled = presets.size > 1,
                containerColor = RespiroColors.Raised,
                contentColor = RespiroColors.Chalk,
                disabledContentColor = RespiroColors.Muted,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(start = 14.dp, end = 10.dp),
                modifier = Modifier
                    .height(40.dp)
                    .semantics { contentDescription = removeCd },
            ) {
                Text(label, style = RespiroType.Numeral.copy(fontSize = 20.sp))
                Icon(painterResource(R.drawable.ic_close), contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
    var input by rememberSaveable { mutableStateOf("") }
    val seconds = input.toIntOrNull()
    val minSec = (RestTimer.MIN_DURATION_MS / 1000).toInt()
    val maxSec = (RestTimer.MAX_DURATION_MS / 1000).toInt()
    val valid = seconds != null && seconds in minSec..maxSec && seconds !in presets && presets.size < Defaults.MAX_PRESETS
    AddRow(
        value = input,
        onValueChange = { input = it.filter(Char::isDigit).take(4) },
        placeholder = stringResource(R.string.settings_presets_add_label),
        unit = null,
        keyboardType = KeyboardType.Number,
        enabled = valid,
        onAdd = {
            onChange(presets + seconds!!)
            input = ""
        },
    )
}

@Composable
private fun PlatesEditor(settings: UserSettings, onChange: (List<PlateStock>) -> Unit, onReset: () -> Unit) {
    val plates = settings.plates
    plates.forEachIndexed { index, plate ->
        if (index > 0) Hairline()
        Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                weightText(plate.weight, settings.unit),
                style = RespiroType.Numeral.copy(fontSize = 22.sp),
                modifier = Modifier.weight(1f),
            )
            val fewerCd = stringResource(R.string.settings_fewer_pairs_cd)
            val moreCd = stringResource(R.string.settings_more_pairs_cd)
            SmallIconButton(R.drawable.ic_minus, fewerCd, enabled = plate.pairs > 0) {
                onChange(plates.map { if (it == plate) it.copy(pairs = it.pairs - 1) else it })
            }
            Text(
                pluralStringResource(R.plurals.settings_pairs, plate.pairs, plate.pairs),
                style = RespiroType.CaptionSmall.copy(fontWeight = FontWeight.SemiBold),
                color = RespiroColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(64.dp),
            )
            SmallIconButton(R.drawable.ic_plus, moreCd, enabled = plate.pairs < MAX_PAIRS) {
                onChange(plates.map { if (it == plate) it.copy(pairs = it.pairs + 1) else it })
            }
            SmallIconButton(
                R.drawable.ic_close,
                stringResource(R.string.settings_remove_cd, weightText(plate.weight, settings.unit)),
                tint = RespiroColors.Muted,
            ) { onChange(plates - plate) }
        }
    }
    var input by rememberSaveable { mutableStateOf("") }
    val weight = Weights.parse(input)?.takeIf { it > 0 && plates.none { p -> p.weight == it } }
    Box(Modifier.padding(top = 8.dp, end = 8.dp)) {
        AddRow(
            value = input,
            onValueChange = { input = it.take(7) },
            placeholder = stringResource(R.string.settings_plate_weight_label),
            unit = unitLabel(settings.unit),
            keyboardType = KeyboardType.Decimal,
            enabled = weight != null,
            onAdd = {
                onChange(plates + PlateStock(weight!!, 2))
                input = ""
            },
        )
    }
    GhostButton(stringResource(R.string.settings_plates_reset), onReset, icon = R.drawable.ic_restart, color = RespiroColors.Muted)
}

@Composable
private fun SmallIconButton(icon: Int, description: String, enabled: Boolean = true, tint: Color = RespiroColors.Chalk, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(RespiroDimens.TouchTarget)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = if (enabled) tint else RespiroColors.Disabled, modifier = Modifier.size(20.dp))
    }
}

/** Inset number field plus an "Add" pill, shared by both Pro editors. */
@Composable
private fun AddRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    unit: String?,
    keyboardType: KeyboardType,
    enabled: Boolean,
    onAdd: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .background(RespiroColors.Inset, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            NumberInput(
                value = value,
                onValueChange = onValueChange,
                style = RespiroType.Body,
                keyboardType = keyboardType,
                placeholder = placeholder,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = placeholder },
            )
            if (unit != null) Text(unit, style = RespiroType.Body.copy(fontSize = 16.sp), color = RespiroColors.Muted)
        }
        PillButton(
            onClick = onAdd,
            enabled = enabled,
            containerColor = RespiroColors.Accent,
            contentColor = RespiroColors.Ground,
            disabledContainerColor = RespiroColors.Raised,
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = Modifier.height(48.dp),
        ) {
            Text(stringResource(R.string.settings_add).caps(), style = RespiroType.TextButton.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun LanguagePicker() {
    val current = remember { AppCompatDelegate.getApplicationLocales().get(0)?.language.orEmpty() }
    val options = listOf(
        "" to stringResource(R.string.settings_language_system),
        "en" to stringResource(R.string.language_english),
        "es" to stringResource(R.string.language_spanish),
    )
    RespiroCard(Modifier.fillMaxWidth().selectableGroup()) {
        options.forEachIndexed { index, (tag, label) ->
            if (index > 0) Hairline()
            val selected = current == tag
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = {
                            // AppCompat persists this and recreates the activity in the new language.
                            AppCompatDelegate.setApplicationLocales(
                                if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag),
                            )
                        },
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RadioButton(
                    selected = selected,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = RespiroColors.Accent, unselectedColor = RespiroColors.Muted),
                )
                Text(label, style = RespiroType.Body)
            }
        }
    }
}
