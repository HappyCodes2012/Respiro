package com.happy.codes.respiro.feature.plates

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.core.ui.R as UiR
import com.happy.codes.respiro.core.ui.Format
import com.happy.codes.respiro.core.designsystem.component.Hairline
import com.happy.codes.respiro.core.designsystem.component.PillButton
import com.happy.codes.respiro.core.designsystem.component.RespiroCard
import com.happy.codes.respiro.core.designsystem.component.RollingText
import com.happy.codes.respiro.core.designsystem.component.SectionLabel
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.ui.unitLabel
import com.happy.codes.respiro.core.ui.weightText

/** Build a bar plate by plate and read the total. Free. */
@Composable
fun TrayMode(ctx: PlatesContext, modifier: Modifier = Modifier) {
    val locale = currentLocale()
    // Plates on one side in the order they went on, kept across rotation as "w,w,w".
    var encoded by rememberSaveable { mutableStateOf("") }
    val perSide = remember(encoded) { encoded.split(",").mapNotNull { it.toLongOrNull() } }
    val undo = remember { mutableStateListOf<String>() }
    fun update(next: List<Long>) {
        undo += encoded
        if (undo.size > 50) undo.removeAt(0)
        encoded = next.joinToString(",")
    }

    val sideSum = perSide.sum()
    val total = ctx.bar + 2 * sideSum
    val sizes = ctx.inventory.filter { it.pairs > 0 }.sortedByDescending { it.weight }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val loadedCd = stringResource(R.string.tray_loaded_cd)
        RespiroCard(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = loadedCd },
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val listText = perSide.joinToString(" · ") { Format.centi(it, locale) }
            val drawingCd = stringResource(R.string.tray_drawing_cd, listText.ifEmpty { "0" })
            BarbellDrawing(
                perSide = perSide,
                maxPlate = ctx.maxPlate,
                palette = ctx.palette,
                collars = ctx.settings.collars,
                onPlateTap = { i -> update(perSide.filterIndexed { j, _ -> j != i }) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .semantics { contentDescription = drawingCd },
            )
            Text(
                stringResource(if (perSide.isEmpty()) R.string.tray_empty else R.string.tray_tap_remove),
                style = RespiroType.CaptionSmall,
                color = RespiroColors.Dim,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Hairline(color = RespiroColors.Divider, modifier = Modifier.padding(vertical = 4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SectionLabel(stringResource(R.string.tray_total))
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RollingText(Format.centi(total, locale), style = RespiroType.Total.copy(fontSize = 58.sp, lineHeight = 58.sp), color = RespiroColors.Accent)
                        Text(unitLabel(ctx.unit), style = RespiroType.Unit.copy(fontSize = 24.sp), color = RespiroColors.Chalk, modifier = Modifier.padding(bottom = 6.dp))
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(R.string.tray_formula, Format.centi(ctx.bar, locale), Format.centi(sideSum, locale)),
                        style = RespiroType.CaptionSmall.copy(fontSize = 14.sp),
                        color = RespiroColors.Muted,
                    )
                    Text(
                        pluralStringResource(R.plurals.tray_plates_per_side, perSide.size, perSide.size),
                        style = RespiroType.CaptionSmall.copy(fontSize = 14.sp),
                        color = RespiroColors.Muted,
                    )
                }
            }
        }

        SectionLabel(stringResource(R.string.tray_add_hint))
        sizes.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { stock ->
                    val onBar = perSide.count { it == stock.weight }
                    TrayButton(
                        centi = stock.weight,
                        count = onBar,
                        enabled = onBar < stock.pairs,
                        palette = ctx.palette,
                        description = stringResource(R.string.tray_add_cd, weightText(stock.weight, ctx.unit)),
                        // Plates go on heaviest first, as on a real bar, whatever order they are tapped in.
                        onClick = { update((perSide + stock.weight).sortedDescending()) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton(
                onClick = { encoded = undo.removeAt(undo.lastIndex) },
                enabled = undo.isNotEmpty(),
                containerColor = RespiroColors.Chip,
                contentColor = RespiroColors.Chalk,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(painterResource(DesignR.drawable.ic_undo), contentDescription = null, modifier = Modifier.size(20.dp))
                Text(stringResource(UiR.string.tray_undo), style = RespiroType.Body.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }
            PillButton(
                onClick = { update(emptyList()) },
                enabled = perSide.isNotEmpty(),
                containerColor = RespiroColors.Chip,
                contentColor = RespiroColors.Chalk,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(painterResource(DesignR.drawable.ic_close), contentDescription = null, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.tray_clear), style = RespiroType.Body.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

/** One plate size in the tray: dot, weight, and "×n" once that size is on the bar. */
@Composable
private fun TrayButton(
    centi: Long,
    count: Int,
    enabled: Boolean,
    palette: PlatePalette,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val border by animateColorAsState(if (count > 0) RespiroColors.Accent else Color.Transparent, label = "trayBorder")
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .height(56.dp)
            .clip(shape)
            .background(RespiroColors.Chip)
            .border(2.dp, border, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .alpha(if (enabled) 1f else 0.45f),
    ) {
        // Leave room on the right for the "×n" badge so long weights like 1.25 never run under it.
        Row(
            Modifier
                .align(Alignment.Center)
                .padding(end = if (count > 0) 18.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlateDot(centi, palette, size = 22.dp)
            Text(Format.centi(centi, currentLocale()), style = RespiroType.Numeral, color = RespiroColors.Chalk)
        }
        if (count > 0) {
            Text(
                "×$count",
                style = RespiroType.NumeralSmall.copy(fontSize = 15.sp, lineHeight = 15.sp),
                color = RespiroColors.Accent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 8.dp),
            )
        }
    }
}
