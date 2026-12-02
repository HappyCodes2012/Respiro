package com.happy.codes.respiro.timer

import com.happy.codes.respiro.data.SettingsRepository
import com.happy.codes.respiro.domain.RestTimer
import com.happy.codes.respiro.domain.TimerState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Single owner of the rest timer. Applies [RestTimer] transitions, persists them,
 * and keeps the exact alarm and the ongoing countdown notification in sync.
 *
 * Uses wall-clock time so a running timer survives process death and reboots
 * (the alarm is RTC_WAKEUP and the end time is persisted).
 */
class TimerController(
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
    private val alarms: TimerAlarmScheduler,
    private val notifications: TimerNotifications,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow<TimerState>(TimerState.Idle(90_000))
    val state: StateFlow<TimerState> = _state.asStateFlow()

    private val loaded = CompletableDeferred<Unit>()

    init {
        scope.launch {
            val restored = settings.loadTimer()?.let { RestTimer.update(it, clock()) }
                ?: TimerState.Idle(settings.current().defaultRestSec * 1000L)
            _state.value = restored
            syncSideEffects(restored)
            settings.saveTimer(restored)
            loaded.complete(Unit)
        }
    }

    suspend fun awaitLoaded() = loaded.await()

    fun start(durationMs: Long? = null) =
        transition { RestTimer.start(it, clock(), durationMs ?: it.durationMs) }

    fun pause() = transition { RestTimer.pause(it, clock()) }

    fun resume() = transition { RestTimer.resume(it, clock()) }

    fun adjust(deltaMs: Long) = transition { RestTimer.adjust(it, deltaMs, clock()) }

    fun reset() = transition { RestTimer.reset(it) }

    /** Called by the UI ticker and on resume; moves Running -> Finished when time is up. */
    fun tick() {
        val current = _state.value
        val updated = RestTimer.update(current, clock())
        if (updated != current) {
            _state.value = updated
            // The alarm receiver owns the "done" alert; just drop the ongoing countdown.
            notifications.cancelRunning()
            scope.launch { settings.saveTimer(updated) }
        }
    }

    /** Called from [TimerAlarmReceiver] once the alarm fires (possibly in a fresh process). */
    suspend fun onAlarmFired() {
        awaitLoaded()
        tick()
        settings.saveTimer(_state.value)
    }

    private inline fun transition(block: (TimerState) -> TimerState) {
        val next = block(_state.value)
        if (next == _state.value) return
        _state.value = next
        syncSideEffects(next)
        scope.launch { settings.saveTimer(next) }
    }

    private fun syncSideEffects(state: TimerState) {
        if (state is TimerState.Running) {
            notifications.cancelDone()
            alarms.schedule(state.endAtMs)
            notifications.showRunning(state.endAtMs)
        } else {
            alarms.cancel()
            notifications.cancelRunning()
        }
    }
}
