package com.happy.codes.respiro

import android.app.Application
import androidx.compose.runtime.staticCompositionLocalOf
import com.happy.codes.respiro.ads.AdsManager
import com.happy.codes.respiro.billing.PlayBillingRepository
import com.happy.codes.respiro.domain.repository.LogExporter
import com.happy.codes.respiro.domain.repository.LogRepository
import com.happy.codes.respiro.domain.repository.RestTimerController
import com.happy.codes.respiro.domain.repository.SettingsRepository
import com.happy.codes.respiro.domain.usecase.LogSetsUseCase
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
    val timerController: RestTimerController,
    val billing: PlayBillingRepository,
    val ads: AdsManager,
    val log: LogRepository,
    val logExporter: LogExporter,
    val logSets: LogSetsUseCase,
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
