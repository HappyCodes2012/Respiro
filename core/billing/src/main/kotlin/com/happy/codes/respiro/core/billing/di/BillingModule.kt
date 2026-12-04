package com.happy.codes.respiro.core.billing.di

import com.happy.codes.respiro.core.billing.PlayBillingRepository
import com.happy.codes.respiro.core.common.di.AppInitializer
import com.happy.codes.respiro.core.domain.repository.EntitlementRepository
import com.happy.codes.respiro.core.common.platform.PurchaseLauncher
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
interface BillingModule {
    @Binds
    fun entitlements(impl: PlayBillingRepository): EntitlementRepository

    @Binds
    fun purchases(impl: PlayBillingRepository): PurchaseLauncher

    companion object {
        /** Connect to Play at start so the cached Pro state is confirmed before any screen asks. */
        @Provides
        @IntoSet
        fun connect(billing: PlayBillingRepository): AppInitializer = AppInitializer(billing::connect)
    }
}
