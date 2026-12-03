package com.happy.codes.respiro.di

import com.happy.codes.respiro.ads.AdsManager
import com.happy.codes.respiro.billing.PlayBillingRepository
import com.happy.codes.respiro.data.DataStoreSettingsRepository
import com.happy.codes.respiro.data.log.AndroidLogExporter
import com.happy.codes.respiro.data.log.RoomLogRepository
import com.happy.codes.respiro.domain.repository.EntitlementRepository
import com.happy.codes.respiro.domain.repository.LogExporter
import com.happy.codes.respiro.domain.repository.LogRepository
import com.happy.codes.respiro.domain.repository.RestTimerController
import com.happy.codes.respiro.domain.repository.SettingsRepository
import com.happy.codes.respiro.timer.TimerController
import com.happy.codes.respiro.ui.platform.AdsConsent
import com.happy.codes.respiro.ui.platform.PurchaseLauncher
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Domain contracts to their Android implementations. */
@Module
@InstallIn(SingletonComponent::class)
interface BindingsModule {
    @Binds fun settings(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds fun log(impl: RoomLogRepository): LogRepository

    @Binds fun entitlements(impl: PlayBillingRepository): EntitlementRepository

    @Binds fun timer(impl: TimerController): RestTimerController

    @Binds fun logExporter(impl: AndroidLogExporter): LogExporter

    @Binds fun purchases(impl: PlayBillingRepository): PurchaseLauncher

    @Binds fun adsConsent(impl: AdsManager): AdsConsent
}
