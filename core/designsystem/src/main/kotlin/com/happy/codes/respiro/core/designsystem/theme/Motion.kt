package com.happy.codes.respiro.core.designsystem.theme

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Motion tokens. Springs for anything the finger moves (presses, toggles, layout),
 * eased tweens for colour and screen changes. Everything settles within ~420 ms so the
 * app feels soft without ever making a lifter wait between sets.
 */
object RespiroMotion {
    const val SHORT = 180
    const val MEDIUM = 280
    const val LONG = 420

    /** Decelerates hard at the end: things arrive and settle rather than stop. */
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Press feedback and toggles: quick, with a hint of bounce. */
    fun <T> snappy(): FiniteAnimationSpec<T> =
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)

    /** Layout and position changes: slower, softly overshooting. */
    fun <T> gentle(): FiniteAnimationSpec<T> =
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)

    /** Screen slides: settles without overshoot so content never wobbles. */
    val slide: FiniteAnimationSpec<IntOffset> =
        spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset(1, 1))

    val size: FiniteAnimationSpec<IntSize> =
        spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntSize(1, 1))

    fun <T> eased(duration: Int = MEDIUM, delay: Int = 0): FiniteAnimationSpec<T> =
        tween(duration, delayMillis = delay, easing = Emphasized)

    /** True when the user turned animations off ("Remove animations" sets the animator scale to 0). */
    fun isReduced(animatorScale: Float): Boolean = animatorScale <= 0f
}

/**
 * Whether looping or purely decorative motion should be skipped. One-shot Compose
 * animations already follow the animator scale; this guards the extras.
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        RespiroMotion.isReduced(Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f))
    }
}

/**
 * Fades and lifts content into place once, when it first appears. [delayMs] staggers siblings.
 * Drawn in a graphics layer, so it never moves layout or the accessibility tree.
 */
@Composable
fun Modifier.riseIn(delayMs: Int = 0, distance: Dp = 16.dp): Modifier {
    val reduced = rememberReduceMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(RespiroMotion.LONG, delayMs, RespiroMotion.Emphasized)) }
    val px = with(LocalDensity.current) { distance.toPx() }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * px
    }
}

/** Grows content from [from] to full size with a soft overshoot, once, after [delayMs]. */
@Composable
fun Modifier.popIn(delayMs: Int = 0, from: Float = 0.4f): Modifier {
    val reduced = rememberReduceMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reduced) return@LaunchedEffect
        delay(delayMs.toLong())
        progress.animateTo(1f, RespiroMotion.gentle())
    }
    return graphicsLayer {
        val scale = from + (1f - from) * progress.value
        scaleX = scale
        scaleY = scale
        alpha = progress.value.coerceIn(0f, 1f)
    }
}

/** Shrinks a touch while [interaction] is pressed and springs back on release. */
@Composable
fun Modifier.pressScale(interaction: InteractionSource, pressed: Float = 0.96f): Modifier {
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) pressed else 1f, RespiroMotion.snappy(), label = "press")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
