package com.happy.codes.respiro.ui.plates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.domain.Defaults
import com.happy.codes.respiro.domain.SavedBar
import com.happy.codes.respiro.domain.Weights
import com.happy.codes.respiro.ui.Format
import com.happy.codes.respiro.ui.components.Hairline
import com.happy.codes.respiro.ui.components.NumberInput
import com.happy.codes.respiro.ui.components.PillButton
import com.happy.codes.respiro.ui.components.RespiroCard
import com.happy.codes.respiro.ui.components.SectionLabel
import com.happy.codes.respiro.ui.components.caps
import com.happy.codes.respiro.ui.currentLocale
import com.happy.codes.respiro.ui.theme.RespiroColors
import com.happy.codes.respiro.ui.theme.RespiroType
import com.happy.codes.respiro.ui.unitLabel
import kotlinx.coroutines.launch

/** Saved bars (Pro): pick the bar in use, delete bars, add your own. */
@Composable
fun BarsManagerScreen(modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    val loaded by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val settings = loaded ?: return
    val locale = currentLocale()
    val bars = settings.savedBars
    val inUse = bars.indexOfFirst { it.weight == settings.barWeight }

    var name by rememberSaveable { mutableStateOf("") }
    var weight by rememberSaveable { mutableStateOf("") }
    val parsed = Weights.parse(weight)?.takeIf { it > 0 }
    val canSave = name.isNotBlank() && parsed != null && bars.size < Defaults.MAX_BARS

    Column(
        modifier = modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)) {
            bars.forEachIndexed { i, bar ->
                if (i > 0) Hairline(color = RespiroColors.Divider)
                val label = barName(bar)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clickable(role = Role.Button) { scope.launch { container.settings.setBarWeight(bar.weight) } }
                        .semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(label, style = RespiroType.Body, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                        if (i == inUse) InUseTag()
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(Format.centi(bar.weight, locale), style = RespiroType.Numeral, color = RespiroColors.Chalk)
                        Text(" " + unitLabel(settings.unit), style = RespiroType.Caption, color = RespiroColors.Muted, modifier = Modifier.padding(bottom = 2.dp))
                    }
                    IconButton(
                        onClick = { scope.launch { container.settings.setSavedBars(bars.filterIndexed { j, _ -> j != i }) } },
                        enabled = bars.size > 1,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.bars_delete_cd, label),
                            tint = if (bars.size > 1) RespiroColors.Muted else RespiroColors.Disabled,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(stringResource(R.string.bars_new))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledBox(stringResource(R.string.bars_name), focused = true, modifier = Modifier.weight(1f)) {
                    val cd = stringResource(R.string.bars_name)
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it.take(24) },
                        singleLine = true,
                        textStyle = RespiroType.NumeralSmall.copy(color = RespiroColors.Chalk),
                        cursorBrush = SolidColor(RespiroColors.Accent),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = cd },
                    )
                }
                LabeledBox(stringResource(R.string.bars_weight), modifier = Modifier.width(120.dp)) {
                    val cd = stringResource(R.string.bars_weight)
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        NumberInput(
                            value = weight,
                            onValueChange = { weight = it.take(6) },
                            style = RespiroType.NumeralSmall,
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = cd },
                        )
                        Text(unitLabel(settings.unit), style = RespiroType.CaptionSmall, color = RespiroColors.Muted)
                    }
                }
            }
        }

        PillButton(
            onClick = {
                if (parsed == null) return@PillButton
                // Free-text names never start with the built-in marker, so they are shown as typed.
                val clean = name.trim().removePrefix(SavedBar.BUILT_IN)
                scope.launch { container.settings.setSavedBars(bars + SavedBar(clean, parsed)) }
                name = ""
                weight = ""
            },
            enabled = canSave,
            containerColor = RespiroColors.Accent,
            contentColor = RespiroColors.Ground,
            disabledContainerColor = RespiroColors.Raised,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Text(stringResource(R.string.bars_save).caps(), style = RespiroType.ButtonSmall)
        }
    }
}

@Composable
private fun InUseTag() {
    Box(
        Modifier
            .height(20.dp)
            .background(RespiroColors.OnAccentMuted, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.bars_in_use).caps(), style = RespiroType.Badge.copy(fontSize = 12.sp), color = RespiroColors.Accent)
    }
}

/** Small labelled input box from the manager designs; [focused] draws the accent outline. */
@Composable
fun LabeledBox(label: String, modifier: Modifier = Modifier, focused: Boolean = false, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .heightIn(min = 56.dp)
            .background(if (focused) RespiroColors.Card else RespiroColors.Chip, shape)
            .then(if (focused) Modifier.border(BorderStroke(2.dp, RespiroColors.Accent), shape) else Modifier)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(label, style = RespiroType.Label, color = RespiroColors.Muted)
        content()
    }
}
