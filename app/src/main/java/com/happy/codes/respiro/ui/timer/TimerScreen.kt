package com.happy.codes.respiro.ui.timer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happy.codes.respiro.LocalAppContainer
import com.happy.codes.respiro.R
import com.happy.codes.respiro.data.UserSettings
import com.happy.codes.respiro.domain.RestTimer
import com.happy.codes.respiro.domain.TimerState
import com.happy.codes.respiro.ui.Format
import kotlinx.coroutines.delay

private const val STEP_MS = 15_000L

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val controller = container.timerController
    val state by controller.state.collectAsStateWithLifecycle()
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val isPro by container.billing.isPro.collectAsStateWithLifecycle()

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state) {
        now = System.currentTimeMillis()
        while (state is TimerState.Running) {
            delay(200)
            now = System.currentTimeMillis()
            controller.tick()
        }
    }

    KeepScreenOn(settings.keepScreenOn && state is TimerState.Running)
    val requestNotifications = rememberNotificationPermissionRequester()

    val remaining = RestTimer.remainingMs(state, now)
    val progress by animateFloatAsState(RestTimer.progress(state, now), label = "timerProgress")
    val remainingText = Format.duration(remaining)
    val remainingCd = stringResource(R.string.timer_remaining_cd, remainingText)

    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(0.9f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 14.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = remainingText,
                    style = TextStyle(fontSize = 88.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = if (state is TimerState.Finished) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { contentDescription = remainingCd },
                )
                Text(
                    text = stringResource(statusLabel(state)),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Text(stringResource(R.string.timer_presets_title), style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth(),
        ) {
            settings.presetsSec(isPro).forEach { sec ->
                val ms = sec * 1000L
                FilterChip(
                    selected = state.durationMs == ms,
                    onClick = {
                        requestNotifications()
                        controller.start(ms)
                    },
                    label = { Text(Format.duration(ms)) },
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val minusCd = stringResource(R.string.timer_minus_15_cd)
            val plusCd = stringResource(R.string.timer_plus_15_cd)
            OutlinedButton(
                onClick = { controller.adjust(-STEP_MS) },
                enabled = state !is TimerState.Finished,
                modifier = Modifier.semantics { contentDescription = minusCd },
            ) { Text(stringResource(R.string.timer_minus_15)) }

            Button(
                onClick = {
                    when (state) {
                        is TimerState.Idle, is TimerState.Finished -> {
                            requestNotifications()
                            controller.start()
                        }
                        is TimerState.Running -> controller.pause()
                        is TimerState.Paused -> controller.resume()
                    }
                },
                modifier = Modifier
                    .height(64.dp)
                    .widthIn(min = 140.dp),
            ) {
                Text(stringResource(primaryLabel(state)), style = MaterialTheme.typography.titleLarge)
            }

            OutlinedButton(
                onClick = { controller.adjust(STEP_MS) },
                enabled = state !is TimerState.Finished,
                modifier = Modifier.semantics { contentDescription = plusCd },
            ) { Text(stringResource(R.string.timer_plus_15)) }
        }

        TextButton(onClick = controller::reset, enabled = state !is TimerState.Idle) {
            Text(stringResource(R.string.timer_reset))
        }
    }
}

private fun statusLabel(state: TimerState): Int = when (state) {
    is TimerState.Idle -> R.string.timer_status_ready
    is TimerState.Running -> R.string.timer_status_running
    is TimerState.Paused -> R.string.timer_status_paused
    is TimerState.Finished -> R.string.timer_status_finished
}

private fun primaryLabel(state: TimerState): Int = when (state) {
    is TimerState.Idle -> R.string.timer_start
    is TimerState.Running -> R.string.timer_pause
    is TimerState.Paused -> R.string.timer_resume
    is TimerState.Finished -> R.string.timer_restart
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
