package com.happy.codes.respiro

import android.app.Application
import androidx.compose.runtime.staticCompositionLocalOf
import com.happy.codes.respiro.ads.AdsManager
import com.happy.codes.respiro.billing.BillingRepository
import com.happy.codes.respiro.data.SettingsRepository
import com.happy.codes.respiro.data.log.LogRepository
import com.happy.codes.respiro.timer.TimerController
import com.happy.codes.respiro.timer.TimerNotifications
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Temporary bridge while screens move to ViewModels: Hilt builds it, Composables still read it
 * through [LocalAppContainer]. Removed once no screen uses it.
 */
@Singleton
class AppContainer @Inject constructor(
    val settings: SettingsRepository,
    val timerNotifications: TimerNotifications,
    val timerController: TimerController,
    val billing: BillingRepository,
    val ads: AdsManager,
    val log: LogRepository,
)

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer not provided") }

@HiltAndroidApp
class RespiroApplication : Application() {
    @Inject lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container.timerNotifications.createChannels()
        container.billing.connect()
    }
}
