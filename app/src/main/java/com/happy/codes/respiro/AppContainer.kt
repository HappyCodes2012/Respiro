package com.happy.codes.respiro

import android.app.Application
import androidx.compose.runtime.staticCompositionLocalOf
import com.happy.codes.respiro.ads.AdsManager
import com.happy.codes.respiro.billing.BillingRepository
import com.happy.codes.respiro.data.SettingsRepository
import com.happy.codes.respiro.data.log.LogDatabase
import com.happy.codes.respiro.data.log.LogRepository
import com.happy.codes.respiro.data.settingsDataStore
import com.happy.codes.respiro.timer.TimerAlarmScheduler
import com.happy.codes.respiro.timer.TimerController
import com.happy.codes.respiro.timer.TimerNotifications
import com.happy.codes.respiro.timer.TimerRunningIndicator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency container: one instance per process, owned by [RespiroApplication]. */
class AppContainer(app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val settings = SettingsRepository(app.settingsDataStore)
    val timerNotifications = TimerNotifications(app)
    val timerController = TimerController(settings, appScope, TimerAlarmScheduler(app), timerNotifications, TimerRunningIndicator(app, timerNotifications))
    val billing = BillingRepository(app, appScope, settings)
    val ads = AdsManager(app, appScope)
    val log = LogRepository(LogDatabase.build(app).logDao())
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer not provided") }

class RespiroApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.timerNotifications.createChannels()
        container.billing.connect()
    }
}
