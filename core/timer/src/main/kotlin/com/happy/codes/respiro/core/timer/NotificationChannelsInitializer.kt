package com.happy.codes.respiro.core.timer

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import com.happy.codes.respiro.core.common.di.AppInitializer
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Creates the timer's notification channels at start, and again whenever an activity is created:
 * an in-app language change recreates the activity, and the channel names follow the new language.
 */
class NotificationChannelsInitializer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notifications: TimerNotifications,
) : AppInitializer {

    override fun initialize() {
        notifications.createChannels()
        (context as Application).registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = notifications.createChannels()
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
