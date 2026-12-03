package com.happy.codes.respiro.di

import com.happy.codes.respiro.domain.repository.SettingsRepository
import com.happy.codes.respiro.timer.TimerAlarmScheduler
import com.happy.codes.respiro.timer.TimerController
import com.happy.codes.respiro.timer.TimerNotifications
import com.happy.codes.respiro.timer.TimerRunningIndicator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TimerModule {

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
