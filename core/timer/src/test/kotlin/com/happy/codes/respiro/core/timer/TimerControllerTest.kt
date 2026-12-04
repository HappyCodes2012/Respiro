package com.happy.codes.respiro.core.timer

import com.happy.codes.respiro.core.domain.TimerState
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.testing.FakeSettingsRepository
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerControllerTest {

    private class FakeAlarm : RestAlarm {
        var scheduledAt: Long? = null
        override fun schedule(atEpochMs: Long) {
            scheduledAt = atEpochMs
        }
        override fun cancel() {
            scheduledAt = null
        }
    }

    private class FakeAlert : RestOverAlert {
        var rings = 0
        var showing = false
        override fun showDone() {
            rings++
            showing = true
        }
        override fun cancelDone() {
            showing = false
        }
    }

    private class FakeIndicator : RunningIndicator {
        var showingUntil: Long? = null
        override fun show(endAt: Long) {
            showingUntil = endAt
        }
        override fun hide() {
            showingUntil = null
        }
    }

    private val settings = FakeSettingsRepository(UserSettings(defaultRestSec = 120))
    private val alarm = FakeAlarm()
    private val alert = FakeAlert()
    private val indicator = FakeIndicator()
    private var now = 1_000_000L

    private fun TestScope.controller(): TimerController =
        TimerController(settings, this, alarm, alert, indicator, clock = { now }).also { advanceUntilIdle() }

    @Test
    fun `first launch starts idle at the default rest and saves it`() = runTest {
        val timer = controller()
        assertEquals(TimerState.Idle(120_000), timer.state.value)
        assertEquals(TimerState.Idle(120_000), settings.timer)
        assertNull(alarm.scheduledAt)
    }

    @Test
    fun `start schedules the alarm, shows the countdown and persists`() = runTest {
        val timer = controller()
        timer.start(90_000)
        advanceUntilIdle()
        val running = TimerState.Running(90_000, now + 90_000)
        assertEquals(running, timer.state.value)
        assertEquals(now + 90_000, alarm.scheduledAt)
        assertEquals(now + 90_000, indicator.showingUntil)
        assertEquals(running, settings.timer)
    }

    @Test
    fun `pause cancels the alarm and the countdown`() = runTest {
        val timer = controller()
        timer.start(90_000)
        now += 30_000
        timer.pause()
        assertEquals(TimerState.Paused(90_000, 60_000), timer.state.value)
        assertNull(alarm.scheduledAt)
        assertNull(indicator.showingUntil)
    }

    @Test
    fun `starting again clears an old rest-over alert`() = runTest {
        val timer = controller()
        alert.showing = true
        timer.start()
        assertTrue(!alert.showing)
    }

    @Test
    fun `tick past the end finishes the rest without ringing`() = runTest {
        val timer = controller()
        timer.start(90_000)
        now += 91_000
        timer.tick()
        assertEquals(TimerState.Finished(90_000, now - 1_000), timer.state.value)
        assertNull(indicator.showingUntil)
        assertEquals("the alarm or the service owns the ring", 0, alert.rings)
    }

    @Test
    fun `rest over rings once even when alarm and service both report it`() = runTest {
        val timer = controller()
        timer.start(90_000)
        now += 90_000
        timer.onRestOver()
        timer.onRestOver()
        assertEquals(1, alert.rings)
        assertTrue(timer.state.value is TimerState.Finished)
    }

    @Test
    fun `a rest over delivered far too late is not rung and the timer is ready again`() = runTest {
        val timer = controller()
        timer.start(90_000)
        now += 90_000 + 3 * 60_000
        timer.onRestOver()
        assertEquals(0, alert.rings)
        assertEquals(TimerState.Idle(90_000), timer.state.value)
    }

    @Test
    fun `a running timer survives process death and gets its alarm back`() = runTest {
        settings.timer = TimerState.Running(90_000, now + 40_000)
        val timer = controller()
        assertEquals(TimerState.Running(90_000, now + 40_000), timer.state.value)
        assertEquals(now + 40_000, alarm.scheduledAt)
        assertEquals(now + 40_000, indicator.showingUntil)
    }

    @Test
    fun `a rest that ended while the process was dead comes back finished`() = runTest {
        settings.timer = TimerState.Running(90_000, now - 10_000)
        val timer = controller()
        assertEquals(TimerState.Finished(90_000, now - 10_000), timer.state.value)
        assertNull(alarm.scheduledAt)
        assertNull(indicator.showingUntil)
    }
}
