package com.happy.codes.respiro.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.core.designsystem.R
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroDimens
import com.happy.codes.respiro.core.designsystem.theme.RespiroMotion
import com.happy.codes.respiro.core.designsystem.theme.RespiroShapes
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.designsystem.theme.pressScale
import com.happy.codes.respiro.core.designsystem.theme.rememberReduceMotion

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
    val track by animateColorAsState(trackColor, RespiroMotion.eased(RespiroMotion.LONG), label = "ringTrack")
    val arc by animateColorAsState(arcColor, RespiroMotion.eased(RespiroMotion.LONG), label = "ringArc")
    Canvas(modifier) {
        val w = stroke.toPx()
        val arcSize = Size(size.minDimension - w, size.minDimension - w)
        val topLeft = Offset((size.width - arcSize.width) / 2, (size.height - arcSize.height) / 2)
        drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(w))
        val sweep = 360f * progress.coerceIn(0f, 1f)
        if (sweep > 0f) {
            drawArc(arc, -90f, sweep, false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round))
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
    val start by animateDpAsState(if (title != null) 8.dp else 20.dp, RespiroMotion.eased(), label = "barStart")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(start = start, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = title,
            transitionSpec = {
                fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM, delay = 60))
                    .togetherWith(fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)))
            },
            contentAlignment = Alignment.CenterStart,
            label = "topBar",
            modifier = Modifier.weight(1f),
        ) { shown ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (shown != null) 4.dp else 10.dp),
            ) {
                // Keyed on the shown title, not onBack, so a fading-out titled bar keeps its arrow.
                if (shown != null) {
                    IconButton(onClick = { onBack?.invoke() }) {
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
                    (shown ?: stringResource(R.string.app_name)).caps(),
                    style = RespiroType.AppBar,
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
        AnimatedVisibility(
            visible = onSettings != null,
            enter = fadeIn(RespiroMotion.eased()) + scaleIn(RespiroMotion.gentle(), initialScale = 0.8f),
            exit = fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)) + scaleOut(RespiroMotion.eased(RespiroMotion.SHORT), targetScale = 0.8f),
        ) {
            IconButton(onClick = { onSettings?.invoke() }) {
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

private const val MAX_NAV_FONT_SCALE = 1.3f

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
                NavBarItem(item, isSelected, onClick = { onSelect(index) }, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** One tab: the lime pill grows out from the icon, colours ease across, the icon gives a small hop. */
@Composable
private fun NavBarItem(item: NavItem, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pillWidth by animateDpAsState(if (isSelected) 60.dp else 32.dp, RespiroMotion.gentle(), label = "pillWidth")
    val pill by animateColorAsState(if (isSelected) RespiroColors.Accent else Color.Transparent, RespiroMotion.eased(), label = "pill")
    val tint by animateColorAsState(if (isSelected) RespiroColors.Ground else RespiroColors.Muted, RespiroMotion.eased(), label = "tint")
    val label by animateColorAsState(if (isSelected) RespiroColors.Chalk else RespiroColors.Muted, RespiroMotion.eased(), label = "label")
    val iconScale by animateFloatAsState(if (isSelected) 1.08f else 1f, RespiroMotion.gentle(), label = "iconScale")
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = isSelected, role = Role.Tab, interactionSource = interaction, indication = null, onClick = onClick)
            .pressScale(interaction, pressed = 0.92f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.size(width = 60.dp, height = 32.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(width = pillWidth, height = 32.dp).background(pill, RoundedCornerShape(16.dp)))
            Icon(
                painterResource(item.icon),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp).scale(iconScale),
            )
        }
        // Labels stop growing at 130% font scale so four tabs still fit; the rest of the app keeps scaling.
        val fontScale = LocalDensity.current.fontScale
        val navStyle = if (fontScale > MAX_NAV_FONT_SCALE) RespiroType.Nav.copy(fontSize = RespiroType.Nav.fontSize * (MAX_NAV_FONT_SCALE / fontScale)) else RespiroType.Nav
        Text(
            item.label,
            style = if (isSelected) navStyle.copy(fontWeight = FontWeight.Bold) else navStyle,
            color = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
    val interaction = remember { MutableInteractionSource() }
    val container by animateColorAsState(if (enabled) containerColor else disabledContainerColor, RespiroMotion.eased(), label = "container")
    val onContainer by animateColorAsState(if (enabled) contentColor else disabledContentColor, RespiroMotion.eased(), label = "content")
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = container,
        contentColor = onContainer,
        border = border,
        interactionSource = interaction,
        modifier = modifier.pressScale(interaction),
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

/**
 * PRO badge. [subtle] is the quieter lime-on-olive version that sits inside chips, rows and
 * buttons next to a feature (the design's inline badge); the solid one heads sections.
 */
@Composable
fun ProBadge(modifier: Modifier = Modifier, subtle: Boolean = false) {
    Box(
        modifier
            .height(if (subtle) 20.dp else 22.dp)
            .background(if (subtle) RespiroColors.OnAccentMuted else RespiroColors.Accent, RoundedCornerShape(11.dp))
            .padding(horizontal = if (subtle) 7.dp else 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(R.string.pro_badge),
            style = if (subtle) RespiroType.Badge.copy(fontSize = 12.sp) else RespiroType.Badge,
            color = if (subtle) RespiroColors.Accent else RespiroColors.Ground,
        )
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
            // Cards grow and shrink softly when their content changes (editors, results, messages).
            .animateContentSize(RespiroMotion.size)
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
    // With these tight line heights an empty text field measures taller than a filled one, so the
    // card around it jumped on the first keystroke. Pin it to the height of one line of its text.
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val lineHeight = remember(style, density) { with(density) { measurer.measure("0", style).size.height.toDp() } }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = style.copy(color = color),
        cursorBrush = SolidColor(RespiroColors.Accent),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        modifier = modifier.height(lineHeight),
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
    val offset by animateDpAsState(if (checked) 24.dp else 0.dp, RespiroMotion.snappy(), label = "thumb")
    val track by animateColorAsState(if (checked) RespiroColors.Accent else RespiroColors.Raised, RespiroMotion.eased(), label = "track")
    val thumb by animateColorAsState(if (checked) RespiroColors.Ground else RespiroColors.Muted, RespiroMotion.eased(), label = "thumbColour")
    Box(
        modifier
            .size(width = 56.dp, height = 32.dp)
            .background(track, RoundedCornerShape(16.dp))
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = offset)
                .size(24.dp)
                .background(thumb, RoundedCornerShape(12.dp)),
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
    val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val thumbX by animateDpAsState(SegmentWidth * index, RespiroMotion.gentle(), label = "segment")
    Box(
        modifier
            .background(RespiroColors.Inset, RoundedCornerShape(24.dp))
            .padding(4.dp),
    ) {
        Box(
            Modifier
                .offset(x = thumbX)
                .size(width = SegmentWidth, height = 40.dp)
                .background(RespiroColors.Accent, RoundedCornerShape(20.dp)),
        )
        Row(Modifier.selectableGroup()) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val text by animateColorAsState(if (isSelected) RespiroColors.Ground else RespiroColors.Muted, RespiroMotion.eased(), label = "segmentText")
                Box(
                    Modifier
                        .size(width = SegmentWidth, height = 40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(value) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = RespiroType.Body.copy(fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold),
                        color = text,
                    )
                }
            }
        }
    }
}

private val SegmentWidth = 64.dp

/**
 * Text whose characters roll like an odometer when they change: digits going up rise in from
 * below, digits going down drop in from above. Characters are matched from the right so
 * "10:00" → "9:59" keeps the seconds aligned. Falls back to plain text when motion is reduced.
 */
@Composable
fun RollingText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    if (rememberReduceMotion()) {
        Text(text, style = style, color = color, maxLines = 1, modifier = modifier)
        return
    }
    Row(modifier) {
        text.forEachIndexed { i, ch ->
            key(text.length - i) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        val up = targetState > initialState
                        val sign = if (up) 1 else -1
                        (slideInVertically(RespiroMotion.slide) { sign * it / 2 } + fadeIn(RespiroMotion.eased(RespiroMotion.SHORT)))
                            .togetherWith(slideOutVertically(RespiroMotion.slide) { -sign * it / 2 } + fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)))
                            .using(SizeTransform(clip = true))
                    },
                    label = "roll",
                ) { c ->
                    Text(c.toString(), style = style, color = color, maxLines = 1)
                }
            }
        }
    }
}
