package com.happy.codes.respiro.core.timer

/**
 * What [TimerController] drives on the platform. The Android classes implement these;
 * unit tests use fakes, so the controller's rules run on the JVM.
 */

/** The exact "rest over" alarm. */
interface RestAlarm {
    fun schedule(atEpochMs: Long)
    fun cancel()
}

/** The "rest over" alert itself (sound, vibration, notification). */
interface RestOverAlert {
    fun showDone()
    fun cancelDone()
}

/** The ongoing countdown while a rest runs (foreground service or plain notification). */
interface RunningIndicator {
    fun show(endAt: Long)
    fun hide()
}
