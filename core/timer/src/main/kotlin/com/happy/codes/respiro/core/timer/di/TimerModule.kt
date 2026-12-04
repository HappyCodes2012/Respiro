package com.happy.codes.respiro.core.timer.di

import com.happy.codes.respiro.core.common.di.ApplicationScope
import com.happy.codes.respiro.core.common.di.AppInitializer
import com.happy.codes.respiro.core.domain.repository.RestTimerController
import com.happy.codes.respiro.core.domain.repository.SettingsRepository
import com.happy.codes.respiro.core.timer.NotificationChannelsInitializer
import com.happy.codes.respiro.core.timer.TimerAlarmScheduler
import com.happy.codes.respiro.core.timer.TimerController
import com.happy.codes.respiro.core.timer.TimerNotifications
import com.happy.codes.respiro.core.timer.TimerRunningIndicator
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.CoroutineScope
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface TimerModule {

    @Binds
    fun restTimer(impl: TimerController): RestTimerController

    @Binds
    @IntoSet
    fun notificationChannels(impl: NotificationChannelsInitializer): AppInitializer

    companion object {
        /** Provided rather than @Inject-constructed: its wall clock is a plain function for tests. */
        @Provides
        @Singleton
        fun timerController(
            settings: SettingsRepository,
            @ApplicationScope scope: CoroutineScope,
            alarms: TimerAlarmScheduler,
            notifications: TimerNotifications,
            running: TimerRunningIndicator,
        ): TimerController = TimerController(settings, scope, alarms, notifications, running)
    }
}
