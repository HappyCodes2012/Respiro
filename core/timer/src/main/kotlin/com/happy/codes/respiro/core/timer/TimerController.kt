package com.happy.codes.respiro.core.timer

import com.happy.codes.respiro.core.domain.repository.RestTimerController
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.domain.RestTimer
import com.happy.codes.respiro.core.domain.TimerState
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
    private val alarms: RestAlarm,
    private val notifications: RestOverAlert,
    private val running: RunningIndicator,
    private val clock: () -> Long = System::currentTimeMillis,
) : RestTimerController {
    /** End time of the rest we already rang for: the alarm and the service may both report it. */
    private var alertedFor: Long? = null
    private val _state = MutableStateFlow<TimerState>(TimerState.Idle(90_000))
    override val state: StateFlow<TimerState> = _state.asStateFlow()

    private val loaded = CompletableDeferred<Unit>()

    init {
        scope.launch {
            val restored = settings.loadTimer()?.let { RestTimer.settle(RestTimer.update(it, clock()), clock(), STALE_ALERT_MS) }
                ?: TimerState.Idle(settings.current().defaultRestSec * 1000L)
            _state.value = restored
            syncSideEffects(restored)
            settings.saveTimer(restored)
            loaded.complete(Unit)
        }
    }

    suspend fun awaitLoaded() = loaded.await()

    override fun start(durationMs: Long?) =
        transition { RestTimer.start(it, clock(), durationMs ?: it.durationMs) }

    override fun pause() = transition { RestTimer.pause(it, clock()) }

    override fun resume() = transition { RestTimer.resume(it, clock()) }

    override fun adjust(deltaMs: Long) = transition { RestTimer.adjust(it, deltaMs, clock()) }

    override fun reset() = transition { RestTimer.reset(it) }

    /**
     * Called by the UI ticker and on resume; moves Running -> Finished when time is up, and an
     * old Finished back to Idle so reopening the app later shows the timer ready.
     */
    override fun tick() {
        val current = _state.value
        val updated = RestTimer.settle(RestTimer.update(current, clock()), clock(), STALE_ALERT_MS)
        if (updated != current) {
            _state.value = updated
            // The alarm / service own the "rest over" alert; just drop the ongoing countdown.
            running.hide()
            scope.launch { settings.saveTimer(updated) }
        }
    }

    /**
     * The rest's end time has come: from the exact alarm ([TimerAlarmReceiver], possibly in a fresh
     * process) or from [TimerService]'s own countdown. Rings once per rest, whichever comes first,
     * and not at all if the system held the alarm back for so long that ringing would only confuse.
     */
    suspend fun onRestOver() {
        awaitLoaded()
        tick()
        val state = _state.value
        if (RestTimer.shouldAlert(state, alertedFor, clock(), STALE_ALERT_MS)) {
            alertedFor = (state as TimerState.Finished).finishedAtMs
            notifications.showDone()
        }
        settings.saveTimer(state)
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
            running.show(state.endAtMs)
        } else {
            alarms.cancel()
            running.hide()
        }
    }

    private companion object {
        /**
         * After this long past the end of a rest the user has moved on: a late alert is dropped
         * and the "rest over" screen goes back to ready.
         */
        const val STALE_ALERT_MS = 2 * 60_000L
    }
}
