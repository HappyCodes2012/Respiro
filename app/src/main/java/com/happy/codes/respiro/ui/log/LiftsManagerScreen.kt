package com.happy.codes.respiro.ui.log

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.domain.MAX_VARIATION_NAME
import com.happy.codes.respiro.domain.Lift
import com.happy.codes.respiro.ui.components.RespiroCard
import com.happy.codes.respiro.ui.components.caps
import com.happy.codes.respiro.ui.theme.RespiroColors
import com.happy.codes.respiro.ui.theme.RespiroType
import kotlinx.coroutines.launch

/** Custom lifts (Pro): variations under squat, bench and deadlift, with how many sets each has. */
@Composable
fun LiftsManagerScreen(modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val loaded by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val settings = loaded ?: return
    val logged by container.log.all.collectAsStateWithLifecycle(initialValue = emptyList())
    val counts = remember(logged) { logged.groupingBy { it.lift to it.variation }.eachCount() }

    Column(
        modifier = modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.lifts_note), style = RespiroType.CaptionSmall.copy(fontSize = 14.sp), color = RespiroColors.Muted)
        Lift.entries.forEach { lift ->
            LiftCard(lift, settings.customLifts[lift].orEmpty(), counts)
        }
    }
}

@Composable
private fun LiftCard(lift: Lift, variations: List<String>, counts: Map<Pair<Lift, String?>, Int>) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    RespiroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
        Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                liftLabel(lift).caps(),
                style = RespiroType.Takeover.copy(fontSize = 24.sp, letterSpacing = 0.08.sp),
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            Text(stringResource(R.string.lifts_built_in).caps(), style = RespiroType.Label, color = RespiroColors.Dim)
        }
        variations.forEach { name ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .branch(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(name, style = RespiroType.Body, modifier = Modifier.weight(1f))
                val n = counts[lift to name] ?: 0
                Text(pluralStringResource(R.plurals.log_sets_count, n, n), style = RespiroType.CaptionSmall.copy(fontSize = 14.sp), color = RespiroColors.Muted)
                IconButton(onClick = { scope.launch { container.settings.removeVariation(lift, name) } }, modifier = Modifier.size(44.dp)) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.bars_delete_cd, name), tint = RespiroColors.Muted, modifier = Modifier.size(20.dp))
                }
            }
        }
        AddVariationRow(lift) { name -> scope.launch { container.settings.addVariation(lift, name) } }
    }
}

/** The design's thin line down the left of a lift's variations, then the indent. */
private fun Modifier.branch(): Modifier = this
    .padding(start = 6.dp)
    .drawBehind {
        drawLine(RespiroColors.Dashed, Offset(1.dp.toPx(), 0f), Offset(1.dp.toPx(), size.height), 2.dp.toPx())
    }
    .padding(start = 14.dp)

@Composable
private fun AddVariationRow(lift: Lift, onAdd: (String) -> Unit) {
    var name by rememberSaveable(lift) { mutableStateOf("") }
    val hint = stringResource(
        when (lift) {
            Lift.SQUAT -> R.string.lifts_add_squat
            Lift.BENCH -> R.string.lifts_add_bench
            Lift.DEADLIFT -> R.string.lifts_add_deadlift
        },
    )
    val submit = {
        if (name.isNotBlank()) {
            onAdd(name)
            name = ""
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(bottom = 4.dp)
            .branch(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.weight(1f)) {
            if (name.isEmpty()) {
                Text(hint, style = RespiroType.Body.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = RespiroColors.Accent)
            }
            BasicTextField(
                value = name,
                onValueChange = { name = it.take(MAX_VARIATION_NAME) },
                singleLine = true,
                textStyle = RespiroType.Body.copy(color = RespiroColors.Chalk),
                cursorBrush = SolidColor(RespiroColors.Accent),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = hint },
            )
        }
        IconButton(onClick = submit, enabled = name.isNotBlank(), modifier = Modifier.size(44.dp)) {
            Icon(
                painterResource(R.drawable.ic_plus),
                contentDescription = stringResource(R.string.settings_add),
                tint = if (name.isNotBlank()) RespiroColors.Accent else RespiroColors.Disabled,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
