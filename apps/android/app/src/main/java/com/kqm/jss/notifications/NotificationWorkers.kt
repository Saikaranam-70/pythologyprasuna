package com.kqm.jss.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kqm.jss.data.local.PreferencesDataStore
import com.kqm.jss.domain.repository.JssRepository
import com.kqm.jss.security.CryptoKeystoreManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationWorkerEntryPoint {
    fun repository(): JssRepository
    fun preferences(): PreferencesDataStore
    fun crypto(): CryptoKeystoreManager
    fun notificationManager(): JssNotificationManager
}

class JssNotificationSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            NotificationWorkerEntryPoint::class.java
        )
        val crypto = entryPoint.crypto()
        if (crypto.getAccessToken().isNullOrBlank()) {
            return Result.success()
        }

        val prefs = entryPoint.preferences()
        val settings = prefs.notificationPreferences.first()
        if (!settings.enabled) {
            return Result.success()
        }

        val seenIds = prefs.seenSystemNotificationIds.first()
        val feed = entryPoint.repository().fetchNotifications().getOrNull() ?: return Result.retry()

        val newlyDelivered = mutableSetOf<String>()
        for (item in feed.items) {
            if (!JssNotificationManager.isUserFacingNotification(item.templateCode, item.title, item.body)) {
                newlyDelivered += item.id
                continue
            }
            if (item.read || item.id in seenIds) continue
            val allowedByCategory = when (item.category.uppercase()) {
                "ORDER", "DEVICE" -> settings.ordersAndSecurity
                else -> settings.newReleases
            }
            if (allowedByCategory) {
                entryPoint.notificationManager().showSystemNotification(
                    notificationId = item.id,
                    title = item.title,
                    body = item.body,
                    category = item.category,
                    actionRoute = item.actionRoute ?: "notifications",
                    bookSlug = item.bookSlug,
                    templateCode = item.templateCode
                )
            }
            newlyDelivered += item.id
        }
        prefs.markSystemNotificationsDelivered(newlyDelivered)
        return Result.success()
    }
}

class StudyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            NotificationWorkerEntryPoint::class.java
        )
        val prefs = entryPoint.preferences()
        val settings = prefs.notificationPreferences.first()
        if (!settings.enabled || !settings.dailyStudyReminder) {
            return Result.success()
        }

        entryPoint.notificationManager().showSystemNotification(
            notificationId = "daily-study-${System.currentTimeMillis() / (1000L * 60L * 60L * 12L)}",
            title = "Continue Your Pathology Revision",
            body = "Open My Library in JSS to resume reading Dr. Siva Kumar's curated editions.",
            category = "REMINDER",
            actionRoute = "library"
        )
        return Result.success()
    }
}

object JssNotificationScheduler {
    private const val WORK_NOTIF_SYNC = "kqm_jss_notification_sync"
    private const val WORK_STUDY_REMINDER = "kqm_jss_daily_study_reminder"

    fun scheduleBackgroundSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<JssNotificationSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NOTIF_SYNC,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun updateStudyReminderSchedule(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_STUDY_REMINDER)
            return
        }
        val request = PeriodicWorkRequestBuilder<StudyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(24, TimeUnit.HOURS)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_STUDY_REMINDER,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
