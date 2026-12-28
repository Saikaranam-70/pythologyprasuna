package com.kqm.jss.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kqm.jss.MainActivity
import com.kqm.jss.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JssNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_ORDERS_ACCOUNT = "kqm_orders_account"
        const val CHANNEL_NEW_RELEASES = "kqm_new_releases"
        const val CHANNEL_STUDY_REMINDERS = "kqm_study_reminders"

        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_ACTION_ROUTE = "extra_action_route"
        const val EXTRA_BOOK_SLUG = "extra_book_slug"

        private val EXCLUDED_TEMPLATE_TOKENS = setOf(
            "LOGIN_OTP",
            "OTP_LOGIN",
            "ADMIN_OTP",
            "ADMIN_LOGIN_OTP",
            "ADMIN_MFA",
            "SUPPORT_INQUIRY"
        )

        /**
         * Defense-in-depth guard ensuring OTP/MFA verification emails never surface
         * in the JSS in-app feed or Android system notification shade.
         */
        fun isUserFacingNotification(templateCode: String?, title: String?, body: String?): Boolean {
            val normalizedTemplate = templateCode?.trim()?.uppercase().orEmpty()
            if (normalizedTemplate.isNotEmpty() && (
                    normalizedTemplate in EXCLUDED_TEMPLATE_TOKENS ||
                        normalizedTemplate.contains("OTP") ||
                        normalizedTemplate.contains("MFA")
                    )
            ) {
                return false
            }
            val combined = "${title.orEmpty()} ${body.orEmpty()}".lowercase()
            if (combined.contains("verification code is") ||
                combined.contains("single-use verification") ||
                combined.contains("one-time login code") ||
                (combined.contains("verification code") && combined.contains("do not share"))
            ) {
                return false
            }
            return true
        }
    }

    fun createNotificationChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val ordersChannel = NotificationChannel(
            CHANNEL_ORDERS_ACCOUNT,
            "Purchases & Account Security",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Book unlock receipts, order updates, and device transfer security alerts."
            enableVibration(true)
        }

        val releasesChannel = NotificationChannel(
            CHANNEL_NEW_RELEASES,
            "New Editions & Announcements",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "New pathology textbooks, study guides, and Knowledge of Quantum Medicine announcements."
        }

        val remindersChannel = NotificationChannel(
            CHANNEL_STUDY_REMINDERS,
            "Daily Study Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Scheduled daily reminders to continue your pathology revision in JSS."
        }

        manager.createNotificationChannels(listOf(ordersChannel, releasesChannel, remindersChannel))
    }

    fun hasSystemPermission(): Boolean {
        val enabledInOs = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!enabledInOs) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showSystemNotification(
        notificationId: String,
        title: String,
        body: String,
        category: String = "ANNOUNCEMENT",
        actionRoute: String? = "notifications",
        bookSlug: String? = null,
        templateCode: String? = null
    ): Boolean {
        if (!isUserFacingNotification(templateCode, title, body)) return false
        if (!hasSystemPermission()) return false
        createNotificationChannels()

        val channelId = when (category.uppercase()) {
            "ORDER", "DEVICE" -> CHANNEL_ORDERS_ACCOUNT
            "REMINDER" -> CHANNEL_STUDY_REMINDERS
            else -> CHANNEL_NEW_RELEASES
        }

        val priority = if (channelId == CHANNEL_ORDERS_ACCOUNT) {
            NotificationCompat.PRIORITY_HIGH
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(EXTRA_ACTION_ROUTE, actionRoute ?: "notifications")
            if (!bookSlug.isNullOrBlank()) {
                putExtra(EXTRA_BOOK_SLUG, bookSlug)
            }
        }

        val requestCode = notificationId.hashCode() and 0x7fffffff
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.kqm_logo)
        }.getOrNull()

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_jss_notification)
            .setColor(0xFF9F1725.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }

        return runCatching {
            NotificationManagerCompat.from(context).notify(requestCode, builder.build())
            true
        }.getOrDefault(false)
    }
}
