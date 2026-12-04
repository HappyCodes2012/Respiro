package com.happy.codes.respiro.core.ads.di

import com.happy.codes.respiro.core.ads.AdsManager
import com.happy.codes.respiro.core.common.platform.AdsConsent
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface AdsModule {
    @Binds
    fun adsConsent(impl: AdsManager): AdsConsent
}
