package com.happy.codes.respiro.feature.timer

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.AnimatedVisibility
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.happy.codes.respiro.core.designsystem.R as DesignR
import com.happy.codes.respiro.core.ui.R as UiR
import com.happy.codes.respiro.core.designsystem.currentLocale
import com.happy.codes.respiro.core.ui.liftLabel
import com.happy.codes.respiro.core.domain.WeightUnit
import com.happy.codes.respiro.core.domain.LogEntry
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.core.domain.RestTimer
import com.happy.codes.respiro.core.domain.TimerState
import com.happy.codes.respiro.core.ui.Format
import com.happy.codes.respiro.core.designsystem.component.GhostButton
import com.happy.codes.respiro.core.designsystem.component.PillButton
import com.happy.codes.respiro.core.designsystem.component.RollingText
import com.happy.codes.respiro.core.designsystem.component.TimerRing
import com.happy.codes.respiro.core.designsystem.component.caps
import com.happy.codes.respiro.core.designsystem.theme.RespiroColors
import com.happy.codes.respiro.core.designsystem.theme.RespiroDimens
import com.happy.codes.respiro.core.designsystem.theme.RespiroMotion
import com.happy.codes.respiro.core.designsystem.theme.RespiroShapes
import com.happy.codes.respiro.core.designsystem.theme.RespiroType
import com.happy.codes.respiro.core.designsystem.theme.rememberReduceMotion
import kotlin.math.abs
import kotlinx.coroutines.delay

private const val STEP_MS = 15_000L
private const val CHIPS_PER_ROW = 4
private const val TICK_MS = 200L

/** Below this jump the ring follows the clock linearly; above it (start, ±15 s, reset) it glides. */
private const val GLIDE_THRESHOLD = 0.02f

/** Every colour the timer needs for one state; see the four "Timer" boards. */
private data class TimerLook(
    val ringTrack: Color,
    val ringArc: Color,
    val number: Color,
    val status: Color,
    val overline: Color,
    val chip: Color,
    val chipText: Color,
    val chipSelected: Color,
    val chipSelectedText: Color,
    val chipSelectedBorder: Color,
    val step: Color,
    val stepText: Color,
    val stepDisabled: Color,
    val stepDisabledText: Color,
    val main: Color,
    val mainText: Color,
    val reset: Color,
)

private val DefaultLook = TimerLook(
    ringTrack = RespiroColors.Raised,
    ringArc = RespiroColors.Accent,
    number = RespiroColors.Chalk,
    status = RespiroColors.Muted,
    overline = RespiroColors.Muted,
    chip = RespiroColors.Chip,
    chipText = RespiroColors.Chalk,
    chipSelected = RespiroColors.Card,
    chipSelectedText = RespiroColors.Accent,
    chipSelectedBorder = RespiroColors.Accent,
    step = RespiroColors.Raised,
    stepText = RespiroColors.Chalk,
    stepDisabled = RespiroColors.Raised,
    stepDisabledText = RespiroColors.Disabled,
    main = RespiroColors.Accent,
    mainText = RespiroColors.Ground,
    reset = RespiroColors.Chalk,
)

private val TakeoverLook = TimerLook(
    ringTrack = RespiroColors.AccentTrack,
    ringArc = RespiroColors.Ground,
    number = RespiroColors.Ground,
    status = RespiroColors.Ground,
    overline = RespiroColors.OnAccentMuted,
    chip = RespiroColors.AccentDim,
    chipText = RespiroColors.Ground,
    chipSelected = RespiroColors.Accent,
    chipSelectedText = RespiroColors.Ground,
    chipSelectedBorder = RespiroColors.Ground,
    step = RespiroColors.AccentDim,
    stepText = RespiroColors.Ground,
    stepDisabled = RespiroColors.AccentDim,
    stepDisabledText = RespiroColors.DisabledOnAccent,
    main = RespiroColors.Ground,
    mainText = RespiroColors.Accent,
    reset = RespiroColors.Ground,
)

private fun lookFor(state: TimerState): TimerLook = when (state) {
    is TimerState.Idle -> DefaultLook
    is TimerState.Running -> DefaultLook.copy(status = RespiroColors.Accent)
    is TimerState.Paused -> DefaultLook.copy(ringArc = RespiroColors.Chalk, status = RespiroColors.Chalk)
    is TimerState.Finished -> TakeoverLook
}

@Composable
fun TimerScreen(onLogAfterRest: (LogEntry?) -> Unit, modifier: Modifier = Modifier, viewModel: TimerViewModel = hiltViewModel()) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val state = ui.timer
    val settings = ui.settings
    val lastSet = ui.lastSet

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state) {
        now = System.currentTimeMillis()
        while (state is TimerState.Running) {
            delay(TICK_MS)
            now = System.currentTimeMillis()
            viewModel.tick()
        }
    }

    KeepScreenOn(settings.keepScreenOn && state is TimerState.Running)
    val requestNotifications = rememberNotificationPermissionRequester()

    val look = lookFor(state)
    val finished = state is TimerState.Finished
    val remaining = RestTimer.remainingMs(state, now)
    // "Rest over" shows a closed ring, as on the takeover board.
    val progress = rememberRingProgress(if (finished) 1f else RestTimer.progress(state, now))

    Column(
        modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TimerDial(
            remainingMs = remaining,
            progress = progress,
            state = state,
            look = look,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )

        QuickStart(
            presetsSec = ui.presetsSec,
            selectedMs = state.durationMs,
            look = look,
            onPick = { ms ->
                requestNotifications()
                viewModel.start(ms)
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(
                text = stringResource(R.string.timer_minus_15),
                description = stringResource(R.string.timer_minus_15_cd),
                enabled = !finished,
                look = look,
                onClick = { viewModel.adjust(-STEP_MS) },
            )
            PillButton(
                onClick = {
                    when (state) {
                        is TimerState.Idle, is TimerState.Finished -> {
                            requestNotifications()
                            viewModel.start()
                        }
                        is TimerState.Running -> viewModel.pause()
                        is TimerState.Paused -> viewModel.resume()
                    }
                },
                containerColor = look.main,
                contentColor = look.mainText,
                modifier = Modifier
                    .weight(1f)
                    .height(RespiroDimens.TimerButton),
            ) {
                AnimatedContent(
                    targetState = PrimaryAction(primaryIcon(state), primaryLabel(state)),
                    transitionSpec = {
                        (fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM)) + scaleIn(RespiroMotion.gentle(), initialScale = 0.85f))
                            .togetherWith(fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)))
                    },
                    label = "primary",
                ) { action ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(action.icon), contentDescription = null, modifier = Modifier.size(26.dp))
                        Text(stringResource(action.label).caps(), style = RespiroType.Button, maxLines = 1)
                    }
                }
            }
            StepButton(
                text = stringResource(R.string.timer_plus_15),
                description = stringResource(R.string.timer_plus_15_cd),
                enabled = !finished,
                look = look,
                onClick = { viewModel.adjust(STEP_MS) },
            )
        }

        // Optional (Settings > Log): one tap logs the set you just rested after.
        AnimatedVisibility(visible = finished && settings.offerLogAfterRest) {
            LogAfterRestButton(lastSet, settings.unit, onClick = { onLogAfterRest(lastSet) })
        }

        GhostButton(
            text = stringResource(R.string.timer_reset),
            onClick = viewModel::reset,
            icon = DesignR.drawable.ic_restart,
            enabled = state !is TimerState.Idle,
            color = look.reset,
            style = if (finished) RespiroType.TextButton.copy(fontWeight = FontWeight.Bold) else RespiroType.TextButton,
        )
    }
}

/** Dark pill on the lime takeover: "Log set" with the set it will repeat underneath. */
@Composable
private fun LogAfterRestButton(last: LogEntry?, unit: WeightUnit, onClick: () -> Unit) {
    val locale = currentLocale()
    PillButton(
        onClick = onClick,
        containerColor = RespiroColors.Ground,
        contentColor = RespiroColors.Accent,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RespiroDimens.PrimaryButton),
    ) {
        Icon(painterResource(DesignR.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(22.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(UiR.string.log_set).caps(), style = RespiroType.ButtonSmall.copy(fontSize = 22.sp))
            if (last != null) {
                Text(
                    stringResource(R.string.timer_log_detail, liftLabel(last.lift), Format.centi(last.weightIn(unit), locale), last.reps),
                    style = RespiroType.CaptionSmall,
                    color = RespiroColors.Chalk,
                )
            }
        }
    }
}

/** Ring plus the big countdown; scales down with the space it gets, never past 332 dp. */
@Composable
private fun TimerDial(remainingMs: Long, progress: Float, state: TimerState, look: TimerLook, modifier: Modifier = Modifier) {
    val remainingText = Format.duration(remainingMs)
    val status = stringResource(statusLabel(state))
    val description = when (state) {
        is TimerState.Paused -> stringResource(R.string.timer_remaining_paused_cd, remainingText)
        is TimerState.Finished -> status
        else -> stringResource(R.string.timer_remaining_cd, remainingText)
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val ring = min(min(maxWidth, maxHeight), RespiroDimens.TimerRing)
        val scale = ring / RespiroDimens.TimerRing
        val density = LocalDensity.current
        // Sized in dp, not sp: the numeral already fills the ring, so it must not grow with font scale.
        val numberSize = with(density) { (132.dp * scale).toSp() }
        val number by animateColorAsState(look.number, RespiroMotion.eased(RespiroMotion.LONG), label = "number")
        val statusColor by animateColorAsState(look.status, RespiroMotion.eased(RespiroMotion.LONG), label = "status")
        Box(Modifier.size(ring).scale(rememberBreath(state is TimerState.Finished)), contentAlignment = Alignment.Center) {
            TimerRing(progress, look.ringTrack, look.ringArc, Modifier.size(ring), stroke = RespiroDimens.TimerStroke * scale.coerceAtLeast(0.7f))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .padding(top = 6.dp)
                    .semantics(mergeDescendants = true) { contentDescription = description },
            ) {
                RollingText(
                    remainingText,
                    style = RespiroType.Timer.copy(fontSize = numberSize, lineHeight = numberSize),
                    color = number,
                )
                // Keep the label inside the ring; long translations ("¡Descanso terminado!") wrap to two lines.
                val statusStyle = if (state is TimerState.Finished) RespiroType.Takeover else RespiroType.Status
                AnimatedContent(
                    targetState = status to statusStyle,
                    transitionSpec = {
                        fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM, delay = 60)).togetherWith(fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)))
                    },
                    contentAlignment = Alignment.Center,
                    label = "status",
                ) { (text, style) ->
                    Text(
                        text.caps(),
                        style = style.copy(fontSize = style.fontSize * scale, lineHeight = style.fontSize * scale * 1.05f),
                        color = statusColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.widthIn(max = ring * 0.8f),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStart(presetsSec: List<Int>, selectedMs: Long, look: TimerLook, onPick: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(R.string.timer_presets_title).caps(),
            style = RespiroType.Overline.copy(fontSize = 14.sp, letterSpacing = 0.14.em),
            color = look.overline,
        )
        presetsSec.chunked(CHIPS_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { sec ->
                    val ms = sec * 1000L
                    val selected = selectedMs == ms
                    val border by animateColorAsState(
                        if (selected) look.chipSelectedBorder else Color.Transparent,
                        RespiroMotion.eased(),
                        label = "chipBorder",
                    )
                    PillButton(
                        onClick = { onPick(ms) },
                        containerColor = if (selected) look.chipSelected else look.chip,
                        contentColor = if (selected) look.chipSelectedText else look.chipText,
                        shape = RespiroShapes.Chip,
                        border = BorderStroke(2.dp, border),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(RespiroDimens.PresetChip)
                            .semantics { this.selected = selected },
                    ) {
                        Text(
                            Format.duration(ms),
                            style = if (selected && look === TakeoverLook) RespiroType.Chip.copy(fontWeight = FontWeight.ExtraBold) else RespiroType.Chip,
                            maxLines = 1,
                        )
                    }
                }
                // Keep chip widths equal on a short last row (Pro users can have up to 8 presets).
                repeat(CHIPS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun StepButton(text: String, description: String, enabled: Boolean, look: TimerLook, onClick: () -> Unit) {
    PillButton(
        onClick = onClick,
        enabled = enabled,
        containerColor = look.step,
        contentColor = look.stepText,
        disabledContainerColor = look.stepDisabled,
        disabledContentColor = look.stepDisabledText,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .size(RespiroDimens.TimerButton)
            .semantics { contentDescription = description },
    ) {
        Text(text, style = RespiroType.Chip, maxLines = 1)
    }
}

/**
 * Ring progress that tracks the 200 ms clock linearly (no stutter from a spring restarting every
 * tick) but glides softly over big jumps such as start, ±15 s and reset.
 */
@Composable
private fun rememberRingProgress(target: Float): Float {
    val anim = remember { Animatable(target) }
    LaunchedEffect(target) {
        val glide = abs(target - anim.value) > GLIDE_THRESHOLD
        anim.animateTo(
            target,
            if (glide) tween(RespiroMotion.LONG, easing = RespiroMotion.Emphasized) else tween(TICK_MS.toInt() + 20, easing = LinearEasing),
        )
    }
    return anim.value
}

/** A slow breathing swell on "Rest over" (1.0 ↔ 1.03), off when animations are reduced. */
@Composable
private fun rememberBreath(active: Boolean): Float {
    if (!active || rememberReduceMotion()) return 1f
    val breath = rememberInfiniteTransition(label = "breath")
    val scale by breath.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(1400, easing = RespiroMotion.Emphasized), RepeatMode.Reverse),
        label = "breathScale",
    )
    return scale
}

@StringRes
private fun statusLabel(state: TimerState): Int = when (state) {
    is TimerState.Idle -> R.string.timer_status_ready
    is TimerState.Running -> R.string.timer_status_running
    is TimerState.Paused -> R.string.timer_status_paused
    is TimerState.Finished -> R.string.timer_status_finished
}

/** Icon and label of the main button; typed so the two resource ids can't be swapped. */
private data class PrimaryAction(@param:DrawableRes val icon: Int, @param:StringRes val label: Int)

@StringRes
private fun primaryLabel(state: TimerState): Int = when (state) {
    is TimerState.Idle -> R.string.timer_start
    is TimerState.Running -> R.string.timer_pause
    is TimerState.Paused -> R.string.timer_resume
    is TimerState.Finished -> R.string.timer_restart
}

@DrawableRes
private fun primaryIcon(state: TimerState): Int = when (state) {
    is TimerState.Idle, is TimerState.Paused -> DesignR.drawable.ic_play
    is TimerState.Running -> DesignR.drawable.ic_pause
    is TimerState.Finished -> DesignR.drawable.ic_restart
}

@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}

/** Asks for POST_NOTIFICATIONS (Android 13+) the first time a timer is started. */
@Composable
private fun rememberNotificationPermissionRequester(): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    return remember(context, launcher) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
