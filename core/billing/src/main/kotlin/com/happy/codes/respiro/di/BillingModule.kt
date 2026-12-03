package com.happy.codes.respiro.di

import com.happy.codes.respiro.billing.PlayBillingRepository
import com.happy.codes.respiro.domain.repository.EntitlementRepository
import com.happy.codes.respiro.ui.platform.PurchaseLauncher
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
