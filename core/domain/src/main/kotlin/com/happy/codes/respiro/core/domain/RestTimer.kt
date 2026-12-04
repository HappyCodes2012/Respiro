package com.happy.codes.respiro.core.domain

/**
 * Rest timer state. Running timers store an absolute end time instead of a
 * ticking counter, so the countdown stays correct across backgrounding,
 * process death and Doze: remaining time is always `endAtMs - now`.
 */
sealed interface TimerState {
    val durationMs: Long

    data class Idle(override val durationMs: Long) : TimerState
    data class Running(override val durationMs: Long, val endAtMs: Long) : TimerState
    data class Paused(override val durationMs: Long, val remainingMs: Long) : TimerState
    data class Finished(override val durationMs: Long, val finishedAtMs: Long) : TimerState
}

/** Pure state transitions for [TimerState]. `now` is any monotonic-enough clock in ms. */
object RestTimer {
    const val MIN_DURATION_MS = 5_000L
    const val MAX_DURATION_MS = 60 * 60_000L

    private fun clampDuration(ms: Long) = ms.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)

    fun start(state: TimerState, now: Long, durationMs: Long = state.durationMs): TimerState.Running {
        val d = clampDuration(durationMs)
        return TimerState.Running(d, now + d)
    }

    fun pause(state: TimerState, now: Long): TimerState = when (state) {
        is TimerState.Running -> {
            val left = state.endAtMs - now
            if (left <= 0) TimerState.Finished(state.durationMs, state.endAtMs)
            else TimerState.Paused(state.durationMs, left)
        }
        else -> state
    }

    fun resume(state: TimerState, now: Long): TimerState = when (state) {
        is TimerState.Paused -> TimerState.Running(state.durationMs, now + state.remainingMs)
        else -> state
    }

    fun adjust(state: TimerState, deltaMs: Long, now: Long): TimerState = when (state) {
        is TimerState.Idle -> TimerState.Idle(clampDuration(state.durationMs + deltaMs))
        is TimerState.Running -> {
            val end = state.endAtMs + deltaMs
            if (end <= now) TimerState.Finished(state.durationMs, now)
            else TimerState.Running(state.durationMs, end)
        }
        is TimerState.Paused -> {
            val left = state.remainingMs + deltaMs
            if (left <= 0) TimerState.Finished(state.durationMs, now)
            else TimerState.Paused(state.durationMs, left)
        }
        is TimerState.Finished -> state
    }

    fun reset(state: TimerState): TimerState.Idle = TimerState.Idle(state.durationMs)

    /** Moves a Running timer to Finished once its end time has passed. */
    fun update(state: TimerState, now: Long): TimerState =
        if (state is TimerState.Running && now >= state.endAtMs) {
            TimerState.Finished(state.durationMs, state.endAtMs)
        } else {
            state
        }

    /**
     * A rest that ended more than [staleAfterMs] ago goes back to ready, so opening the app
     * later doesn't greet the user with an old "rest over" screen.
     */
    fun settle(state: TimerState, now: Long, staleAfterMs: Long): TimerState =
        if (state is TimerState.Finished && now - state.finishedAtMs > staleAfterMs) TimerState.Idle(state.durationMs) else state

    /**
     * Should "rest over" ring now? Only for a rest that ran out (not one reset or adjusted away),
     * only once per rest ([alertedFor] is the end time already rung for), and not when the
     * system delivered the end so late ([staleAfterMs]) that ringing would only confuse.
     */
    fun shouldAlert(state: TimerState, alertedFor: Long?, now: Long, staleAfterMs: Long): Boolean =
        state is TimerState.Finished && state.finishedAtMs != alertedFor && now - state.finishedAtMs <= staleAfterMs

    fun remainingMs(state: TimerState, now: Long): Long = when (state) {
        is TimerState.Idle -> state.durationMs
        is TimerState.Running -> (state.endAtMs - now).coerceAtLeast(0)
        is TimerState.Paused -> state.remainingMs
        is TimerState.Finished -> 0
    }

    /** 1.0 = full, 0.0 = done. */
    fun progress(state: TimerState, now: Long): Float {
        if (state.durationMs <= 0) return 0f
        return (remainingMs(state, now).toFloat() / state.durationMs).coerceIn(0f, 1f)
    }
}
