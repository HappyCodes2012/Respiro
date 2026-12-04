package com.happy.codes.respiro.core.domain.repository

import com.happy.codes.respiro.core.domain.TimerState
import kotlinx.coroutines.flow.StateFlow

/** The single rest timer. Survives process death: state is persisted and the end is an alarm. */
interface RestTimerController {
    val state: StateFlow<TimerState>

    fun start(durationMs: Long? = null)
    fun pause()
    fun resume()
    fun adjust(deltaMs: Long)
    fun reset()

    /** Moves Running -> Finished when time is up; called by the UI ticker and on resume. */
    fun tick()
}
