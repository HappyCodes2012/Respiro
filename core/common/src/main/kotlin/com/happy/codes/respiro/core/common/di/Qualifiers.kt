package com.happy.codes.respiro.core.common.di

import javax.inject.Qualifier

/** Process-wide scope for work that must outlive any screen (billing, timer persistence). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
