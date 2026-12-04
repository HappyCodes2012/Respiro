package com.happy.codes.respiro.di

import android.content.Context
import com.happy.codes.respiro.data.log.AndroidLogExporter
import com.happy.codes.respiro.data.log.LogDao
import com.happy.codes.respiro.data.log.LogDatabase
import com.happy.codes.respiro.data.log.RoomLogRepository
import com.happy.codes.respiro.domain.repository.LogExporter
import com.happy.codes.respiro.domain.repository.LogRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface DatabaseModule {

    @Binds
    fun log(impl: RoomLogRepository): LogRepository

    @Binds
    fun logExporter(impl: AndroidLogExporter): LogExporter

    companion object {
        @Provides
        @Singleton
        fun logDatabase(@ApplicationContext context: Context): LogDatabase = LogDatabase.build(context)

        @Provides
        fun logDao(db: LogDatabase): LogDao = db.logDao()
    }
}
