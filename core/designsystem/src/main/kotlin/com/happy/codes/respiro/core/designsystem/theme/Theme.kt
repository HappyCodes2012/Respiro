package com.happy.codes.respiro.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** Corner radii, dp. */
object RespiroShapes {
    val Tile = RoundedCornerShape(16.dp)
    val Chip = RoundedCornerShape(18.dp)
    val Field = RoundedCornerShape(24.dp)
    val Card = RoundedCornerShape(28.dp)
    val Pill = RoundedCornerShape(36.dp)
}

/** Fixed sizes, dp. */
object RespiroDimens {
    val ScreenMargin = 24.dp
    val TouchTarget = 48.dp
    val PrimaryButton = 56.dp
    val TimerButton = 72.dp
    val PresetChip = 52.dp
    val PlatesField = 88.dp
    val TimerRing = 332.dp
    val TimerStroke = 14.dp
}

private val ColorScheme = darkColorScheme(
    primary = RespiroColors.Accent,
    onPrimary = RespiroColors.Ground,
    primaryContainer = RespiroColors.Accent,
    onPrimaryContainer = RespiroColors.Ground,
    secondary = RespiroColors.Muted,
    onSecondary = RespiroColors.Ground,
    secondaryContainer = RespiroColors.Raised,
    onSecondaryContainer = RespiroColors.Chalk,
    tertiary = RespiroColors.Accent,
    onTertiary = RespiroColors.Ground,
    background = RespiroColors.Ground,
    onBackground = RespiroColors.Chalk,
    surface = RespiroColors.Ground,
    onSurface = RespiroColors.Chalk,
    surfaceVariant = RespiroColors.Card,
    onSurfaceVariant = RespiroColors.Muted,
    surfaceContainerLowest = RespiroColors.Ground,
    surfaceContainerLow = RespiroColors.Nav,
    surfaceContainer = RespiroColors.Card,
    surfaceContainerHigh = RespiroColors.Chip,
    surfaceContainerHighest = RespiroColors.Raised,
    inverseSurface = RespiroColors.Chalk,
    inverseOnSurface = RespiroColors.Ground,
    inversePrimary = RespiroColors.AccentDim,
    outline = RespiroColors.Dashed,
    outlineVariant = RespiroColors.Line,
    error = RespiroColors.Error,
    onError = RespiroColors.Ground,
)

/** Dark-only, fixed palette: no dynamic colour, no light scheme (see the token board). */
@Composable
fun RespiroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ColorScheme,
        typography = Typography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RespiroShapes.Tile,
            medium = RespiroShapes.Chip,
            large = RespiroShapes.Card,
            extraLarge = RespiroShapes.Card,
        ),
        content = content,
    )
}
