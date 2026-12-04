package com.happy.codes.respiro.core.common.di

/**
 * Work a module needs at process start (connect to a store, create notification channels).
 * Contribute with `@Binds @IntoSet`; the Application runs every one in onCreate.
 */
fun interface AppInitializer {
    fun initialize()
}
