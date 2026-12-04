package com.happy.codes.respiro.core.domain.testing

import com.happy.codes.respiro.core.domain.RestTimer
import com.happy.codes.respiro.core.domain.TimerState
import com.happy.codes.respiro.core.domain.repository.RestTimerController
import kotlinx.coroutines.flow.MutableStateFlow

/** Applies the real [RestTimer] transitions against a clock the test moves by hand. */
class FakeRestTimerController(var now: Long = 0L, initial: TimerState = TimerState.Idle(90_000)) : RestTimerController {
    override val state = MutableStateFlow(initial)

    override fun start(durationMs: Long?) {
        state.value = RestTimer.start(state.value, now, durationMs ?: state.value.durationMs)
    }
    override fun pause() {
        state.value = RestTimer.pause(state.value, now)
    }
    override fun resume() {
        state.value = RestTimer.resume(state.value, now)
    }
    override fun adjust(deltaMs: Long) {
        state.value = RestTimer.adjust(state.value, deltaMs, now)
    }
    override fun reset() {
        state.value = RestTimer.reset(state.value)
    }
    override fun tick() {
        state.value = RestTimer.update(state.value, now)
    }
}
