package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class RestTimerTest {

    private val t0 = 1_000_000L

    @Test
    fun `start computes end time from now`() {
        val s = RestTimer.start(TimerState.Idle(90_000), now = t0)
        assertEquals(TimerState.Running(90_000, t0 + 90_000), s)
        assertEquals(90_000, RestTimer.remainingMs(s, t0))
        assertEquals(30_000, RestTimer.remainingMs(s, t0 + 60_000))
    }

    @Test
    fun `start with explicit duration overrides stored duration`() {
        val s = RestTimer.start(TimerState.Idle(90_000), now = t0, durationMs = 60_000)
        assertEquals(TimerState.Running(60_000, t0 + 60_000), s)
    }

    @Test
    fun `update finishes once end time passes`() {
        val running = RestTimer.start(TimerState.Idle(60_000), t0)
        assertEquals(running, RestTimer.update(running, t0 + 59_999))
        assertEquals(TimerState.Finished(60_000, t0 + 60_000), RestTimer.update(running, t0 + 120_000))
    }

    @Test
    fun `remaining never goes negative`() {
        val running = RestTimer.start(TimerState.Idle(60_000), t0)
        assertEquals(0, RestTimer.remainingMs(running, t0 + 500_000))
    }

    @Test
    fun `pause and resume keep remaining time`() {
        val running = RestTimer.start(TimerState.Idle(60_000), t0)
        val paused = RestTimer.pause(running, t0 + 20_000)
        assertEquals(TimerState.Paused(60_000, 40_000), paused)
        assertEquals(40_000, RestTimer.remainingMs(paused, t0 + 999_999))
        val resumed = RestTimer.resume(paused, t0 + 100_000)
        assertEquals(TimerState.Running(60_000, t0 + 140_000), resumed)
    }

    @Test
    fun `adjust adds and removes time while running`() {
        val running = RestTimer.start(TimerState.Idle(60_000), t0)
        val plus = RestTimer.adjust(running, 15_000, t0)
        assertEquals(75_000, RestTimer.remainingMs(plus, t0))
        val minus = RestTimer.adjust(running, -15_000, t0)
        assertEquals(45_000, RestTimer.remainingMs(minus, t0))
    }

    @Test
    fun `removing more time than remains finishes the timer`() {
        val running = RestTimer.start(TimerState.Idle(60_000), t0)
        val s = RestTimer.adjust(running, -15_000, t0 + 50_000)
        assertTrue(s is TimerState.Finished)
    }

    @Test
    fun `adjust on idle changes duration within bounds`() {
        assertEquals(TimerState.Idle(105_000), RestTimer.adjust(TimerState.Idle(90_000), 15_000, t0))
        assertEquals(
            TimerState.Idle(RestTimer.MIN_DURATION_MS),
            RestTimer.adjust(TimerState.Idle(10_000), -15_000, t0),
        )
        assertEquals(
            TimerState.Idle(RestTimer.MAX_DURATION_MS),
            RestTimer.adjust(TimerState.Idle(RestTimer.MAX_DURATION_MS), 15_000, t0),
        )
    }

    @Test
    fun `adjust on paused changes remaining`() {
        val s = RestTimer.adjust(TimerState.Paused(60_000, 30_000), 15_000, t0)
        assertEquals(TimerState.Paused(60_000, 45_000), s)
    }

    @Test
    fun `reset returns to idle keeping duration`() {
        val running = RestTimer.start(TimerState.Idle(60_000), t0)
        assertEquals(TimerState.Idle(60_000), RestTimer.reset(running))
    }

    @Test
    fun `progress goes from one to zero`() {
        val running = RestTimer.start(TimerState.Idle(60_000), t0)
        assertEquals(1f, RestTimer.progress(running, t0), 0.001f)
        assertEquals(0.5f, RestTimer.progress(running, t0 + 30_000), 0.001f)
        assertEquals(0f, RestTimer.progress(TimerState.Finished(60_000, t0), t0), 0.001f)
        assertEquals(1f, RestTimer.progress(TimerState.Idle(60_000), t0), 0.001f)
    }

    @Test
    fun `start clamps duration to bounds`() {
        val s = RestTimer.start(TimerState.Idle(60_000), t0, durationMs = 1_000)
        assertEquals(RestTimer.MIN_DURATION_MS, s.durationMs)
    }

    @Test
    fun `rest over rings once, for a rest that ran out, unless very late`() {
        val finished = TimerState.Finished(90_000, finishedAtMs = 1_000_000)
        val stale = 120_000L
        assertTrue(RestTimer.shouldAlert(finished, alertedFor = null, now = 1_000_500, staleAfterMs = stale))
        // The alarm and the service both report the same end: only the first rings.
        assertFalse(RestTimer.shouldAlert(finished, alertedFor = 1_000_000, now = 1_000_600, staleAfterMs = stale))
        // Held back by the system for ten minutes: drop it.
        assertFalse(RestTimer.shouldAlert(finished, alertedFor = null, now = 1_600_000, staleAfterMs = stale))
        // Not finished: nothing to ring for.
        assertFalse(RestTimer.shouldAlert(TimerState.Running(90_000, 1_090_000), null, 1_000_000, stale))
        assertFalse(RestTimer.shouldAlert(TimerState.Idle(90_000), null, 1_000_000, stale))
    }

    @Test
    fun `an old rest over goes back to ready, a fresh one stays`() {
        val finished = TimerState.Finished(90_000, finishedAtMs = 1_000_000)
        assertEquals(finished, RestTimer.settle(finished, now = 1_060_000, staleAfterMs = 120_000))
        assertEquals(TimerState.Idle(90_000), RestTimer.settle(finished, now = 1_200_001, staleAfterMs = 120_000))
        val running = TimerState.Running(90_000, 1_090_000)
        assertEquals(running, RestTimer.settle(running, now = 9_000_000, staleAfterMs = 120_000))
    }
}
