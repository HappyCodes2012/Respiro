package com.happy.codes.respiro.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.happy.codes.respiro.R
import com.happy.codes.respiro.ui.currentLocale
import com.happy.codes.respiro.ui.theme.RespiroColors
import com.happy.codes.respiro.ui.theme.RespiroDimens
import com.happy.codes.respiro.ui.theme.RespiroShapes
import com.happy.codes.respiro.ui.theme.RespiroType

/** Upper-cases for the "caps" text styles, using the UI locale. */
@Composable
fun String.caps(): String = uppercase(currentLocale())

/** The open-ring brand mark: a round-capped arc with a gap at the top right. */
@Composable
fun RingLogo(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    strokeRatio: Float = 4f / 28f,
    color: Color = RespiroColors.Accent,
) {
    Canvas(modifier.size(size)) {
        val d = this.size.minDimension
        val stroke = d * strokeRatio
        // Ring radius is 10.5 of 28 in the source SVG.
        val radius = d * 10.5f / 28f
        val topLeft = Offset(center.x - radius, center.y - radius)
        drawArc(
            color = color,
            startAngle = -75f,
            sweepAngle = 284f,
            useCenter = false,
            topLeft = topLeft,
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

/** Countdown ring: full track plus a round-capped arc from 12 o'clock, clockwise. */
@Composable
fun TimerRing(
    progress: Float,
    trackColor: Color,
    arcColor: Color,
    modifier: Modifier = Modifier,
    stroke: Dp = RespiroDimens.TimerStroke,
) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val arcSize = Size(size.minDimension - w, size.minDimension - w)
        val topLeft = Offset((size.width - arcSize.width) / 2, (size.height - arcSize.height) / 2)
        drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = Stroke(w))
        val sweep = 360f * progress.coerceIn(0f, 1f)
        if (sweep > 0f) {
            drawArc(arcColor, -90f, sweep, false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round))
        }
    }
}

/**
 * App bar. With [onBack] it shows a back arrow and [title]; otherwise the brand mark,
 * "RESPIRO" and a settings button.
 */
@Composable
fun RespiroTopBar(
    title: String?,
    onBack: (() -> Unit)?,
    onSettings: (() -> Unit)?,
    modifier: Modifier = Modifier,
    contentColor: Color = RespiroColors.Chalk,
    logoColor: Color = RespiroColors.Accent,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(start = if (onBack != null) 8.dp else 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (onBack != null) 4.dp else 10.dp),
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    painterResource(R.drawable.ic_back),
                    stringResource(R.string.action_back),
                    tint = contentColor,
                    modifier = Modifier.size(26.dp),
                )
            }
        } else {
            RingLogo(color = logoColor)
        }
        Text(
            (title ?: stringResource(R.string.app_name)).caps(),
            style = RespiroType.AppBar,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        if (onSettings != null) {
            IconButton(onClick = onSettings) {
                Icon(
                    painterResource(R.drawable.ic_settings),
                    stringResource(R.string.action_settings),
                    tint = contentColor,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

data class NavItem(val label: String, @DrawableRes val icon: Int)

/** Bottom navigation: the selected item gets a lime pill behind its icon. */
@Composable
fun RespiroNavBar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.background(RespiroColors.Nav)) {
        Hairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp)
                .padding(start = 8.dp, end = 8.dp, top = 8.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        Modifier
                            .size(width = 60.dp, height = 32.dp)
                            .background(if (isSelected) RespiroColors.Accent else Color.Transparent, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(item.icon),
                            contentDescription = null,
                            tint = if (isSelected) RespiroColors.Ground else RespiroColors.Muted,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        item.label,
                        style = if (isSelected) RespiroType.Nav.copy(fontWeight = FontWeight.Bold) else RespiroType.Nav,
                        color = if (isSelected) RespiroColors.Chalk else RespiroColors.Muted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Rounded filled button used for every primary and secondary action. */
@Composable
fun PillButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledContainerColor: Color = containerColor,
    disabledContentColor: Color = RespiroColors.Disabled,
    shape: Shape = RespiroShapes.Pill,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = if (enabled) containerColor else disabledContainerColor,
        contentColor = if (enabled) contentColor else disabledContentColor,
        border = border,
        modifier = modifier,
    ) {
        Row(
            Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** Transparent caps text button with an optional leading icon ("Reset", "Restore purchase"). */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    color: Color = RespiroColors.Chalk,
    disabledColor: Color = RespiroColors.Disabled,
    style: TextStyle = RespiroType.TextButton,
) {
    PillButton(
        onClick = onClick,
        containerColor = Color.Transparent,
        contentColor = color,
        disabledContentColor = disabledColor,
        enabled = enabled,
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        modifier = modifier.height(RespiroDimens.TouchTarget),
    ) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(22.dp))
        Text(text.caps(), style = style)
    }
}

/** Caps section label, optionally followed by a PRO badge. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, pro: Boolean = false, color: Color = RespiroColors.Muted) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text.caps(), style = RespiroType.Overline, color = color)
        if (pro) ProBadge()
    }
}

@Composable
fun ProBadge(modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(22.dp)
            .background(RespiroColors.Accent, RoundedCornerShape(11.dp))
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.pro_badge), style = RespiroType.Badge, color = RespiroColors.Ground)
    }
}

/** Card surface: a tone step, no shadow. */
@Composable
fun RespiroCard(
    modifier: Modifier = Modifier,
    color: Color = RespiroColors.Card,
    shape: Shape = RespiroShapes.Card,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(color)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

@Composable
fun Hairline(modifier: Modifier = Modifier, color: Color = RespiroColors.Line) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

/** Bare large-number input with no box or label; callers frame it in a card. */
@Composable
fun NumberInput(
    value: String,
    onValueChange: (String) -> Unit,
    style: TextStyle,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Decimal,
    imeAction: ImeAction = ImeAction.Done,
    color: Color = RespiroColors.Chalk,
    placeholder: String? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = style.copy(color = color),
        cursorBrush = SolidColor(RespiroColors.Accent),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        modifier = modifier,
        decorationBox = { inner ->
            Box {
                if (value.isEmpty() && placeholder != null) {
                    Text(placeholder, style = style, color = RespiroColors.Disabled, maxLines = 1)
                }
                inner()
            }
        },
    )
}

/** Visual switch from the design (56 × 32). Put `toggleable` on the row that holds it. */
@Composable
fun RespiroSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(width = 56.dp, height = 32.dp)
            .background(if (checked) RespiroColors.Accent else RespiroColors.Raised, RoundedCornerShape(16.dp))
            .padding(4.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .background(if (checked) RespiroColors.Ground else RespiroColors.Muted, RoundedCornerShape(12.dp)),
        )
    }
}

/** Segmented control ("kg | lb"). */
@Composable
fun <T> SegmentedToggle(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .background(RespiroColors.Inset, RoundedCornerShape(24.dp))
            .padding(4.dp)
            .selectableGroup(),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                Modifier
                    .size(width = 64.dp, height = 40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) RespiroColors.Accent else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(value) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = RespiroType.Body.copy(fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold),
                    color = if (isSelected) RespiroColors.Ground else RespiroColors.Muted,
                )
            }
        }
    }
}
