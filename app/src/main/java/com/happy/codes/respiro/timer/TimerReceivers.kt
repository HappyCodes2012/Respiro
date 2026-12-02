package com.happy.codes.respiro.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.happy.codes.respiro.RespiroApplication
import kotlinx.coroutines.launch

/** Fires when the rest period ends, even if the app was killed or the phone is dozing. */
class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as RespiroApplication).container
        container.timerNotifications.showDone()
        val pending = goAsync()
        container.appScope.launch {
            try {
                container.timerController.onAlarmFired()
            } finally {
                pending.finish()
            }
        }
    }
}

/**
 * Alarms are cleared on reboot and app update. Loading the controller re-applies the
 * persisted state: a still-running timer gets its alarm and notification back.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val container = (context.applicationContext as RespiroApplication).container
        val pending = goAsync()
        container.appScope.launch {
            try {
                container.timerController.awaitLoaded()
            } finally {
                pending.finish()
            }
        }
    }
}
