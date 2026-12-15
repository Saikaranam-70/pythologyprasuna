package com.kqm.jss

import android.app.Application
import com.kqm.jss.notifications.JssNotificationManager
import com.kqm.jss.notifications.JssNotificationScheduler
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class JssApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        JssNotificationManager(this).createNotificationChannels()
        JssNotificationScheduler.scheduleBackgroundSync(this)
    }
}
