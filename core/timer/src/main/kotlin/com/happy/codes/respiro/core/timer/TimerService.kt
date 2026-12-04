package com.happy.codes.respiro.core.timer

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the app's process alive while a rest is running.
 *
 * Some Android builds (HyperOS/MIUI and other aggressive battery managers) freeze an app a few
 * seconds after it leaves the screen and hold its alarms until it is opened again, so the
 * "rest over" alarm alone never rings. A foreground service is not frozen, so the exact alarm is
 * delivered on time; the service also alerts at the end time itself as a second line of defence.
 * Its notification is the same countdown notification the timer always had.
 */
@AndroidEntryPoint
class TimerService : Service() {

    @Inject lateinit var notifications: TimerNotifications

    @Inject lateinit var controller: TimerController

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var countdown: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val endAt = intent?.getLongExtra(EXTRA_END_AT, 0L) ?: 0L
        if (intent?.action != ACTION_RUN || endAt <= 0L) {
            stopSelf()
            return START_NOT_STICKY
        }
        val notification = notifications.buildRunning(endAt)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, TimerNotifications.ID_RUNNING, notification, type)

        countdown?.cancel()
        countdown = scope.launch {
            delay((endAt - System.currentTimeMillis()).coerceAtLeast(0L))
            controller.onRestOver()
            stopSelf()
        }
        // If the system kills the service, the alarm still rings; don't restart with a stale end time.
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_RUN = "com.happy.codes.respiro.timer.RUN"
        private const val EXTRA_END_AT = "end_at"

        fun intent(context: Context, endAt: Long): Intent =
            Intent(context, TimerService::class.java).setAction(ACTION_RUN).putExtra(EXTRA_END_AT, endAt)

        fun stopIntent(context: Context): Intent = Intent(context, TimerService::class.java)
    }
}

/**
 * Shows that a rest is running: the foreground service when Android allows starting one, the
 * plain countdown notification otherwise (the alarm still rings in that case on most phones).
 */
@Singleton
class TimerRunningIndicator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notifications: TimerNotifications,
) : RunningIndicator {

    override fun show(endAt: Long) {
        try {
            ContextCompat.startForegroundService(context, TimerService.intent(context, endAt))
        } catch (_: IllegalStateException) {
            // ForegroundServiceStartNotAllowedException (a subclass) when started from the
            // background without an exemption, or a plain IllegalStateException on older versions.
            notifications.showRunning(endAt)
        } catch (_: SecurityException) {
            notifications.showRunning(endAt)
        }
    }

    override fun hide() {
        context.stopService(TimerService.stopIntent(context))
        notifications.cancelRunning()
    }
}
