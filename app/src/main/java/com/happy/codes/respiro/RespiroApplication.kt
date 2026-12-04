package com.happy.codes.respiro

import android.app.Application
import com.happy.codes.respiro.core.common.di.AppInitializer
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class RespiroApplication : Application() {
    /** Each core module's start-up work (billing connection, notification channels). */
    @Inject lateinit var initializers: Set<@JvmSuppressWildcards AppInitializer>

    override fun onCreate() {
        super.onCreate()
        initializers.forEach(AppInitializer::initialize)
    }
}
