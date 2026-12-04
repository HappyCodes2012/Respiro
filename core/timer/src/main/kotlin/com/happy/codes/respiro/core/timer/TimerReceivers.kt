package com.happy.codes.respiro.core.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.happy.codes.respiro.core.common.di.ApplicationScope
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Receivers look their dependencies up instead of using @AndroidEntryPoint: field injection on a
 * BroadcastReceiver depends on a super.onReceive() call that Kotlin can't make on an abstract method.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface TimerReceiverEntryPoint {
    fun timerController(): TimerController

    @ApplicationScope
    fun appScope(): CoroutineScope
}

private fun Context.timerEntryPoint(): TimerReceiverEntryPoint =
    EntryPointAccessors.fromApplication(applicationContext, TimerReceiverEntryPoint::class.java)

/** Fires when the rest period ends, even if the app was killed or the phone is dozing. */
class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val deps = context.timerEntryPoint()
        val pending = goAsync()
        deps.appScope().launch {
            try {
                deps.timerController().onRestOver()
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
        val deps = context.timerEntryPoint()
        val pending = goAsync()
        deps.appScope().launch {
            try {
                deps.timerController().awaitLoaded()
            } finally {
                pending.finish()
            }
        }
    }
}
