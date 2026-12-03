package com.happy.codes.respiro

import android.app.Application
import com.happy.codes.respiro.billing.PlayBillingRepository
import com.happy.codes.respiro.timer.TimerNotifications
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class RespiroApplication : Application() {
    @Inject lateinit var timerNotifications: TimerNotifications

    @Inject lateinit var billing: PlayBillingRepository

    override fun onCreate() {
        super.onCreate()
        timerNotifications.createChannels()
        billing.connect()
    }
}
