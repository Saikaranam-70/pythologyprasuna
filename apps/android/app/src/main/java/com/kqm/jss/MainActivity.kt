package com.kqm.jss

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.kqm.jss.data.local.AppThemeMode
import com.kqm.jss.data.local.PreferencesDataStore
import com.kqm.jss.notifications.JssNotificationManager
import com.kqm.jss.ui.navigation.JssNavHost
import com.kqm.jss.ui.theme.JssTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationDeepLink(
    val notificationId: String?,
    val route: String,
    val bookSlug: String? = null,
    val nonce: Long = System.nanoTime()
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesDataStore: PreferencesDataStore

    private var pendingDeepLink by mutableStateOf<NotificationDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractNotificationDeepLink(intent)

        setContent {
            val themeMode by preferencesDataStore.themeMode.collectAsState(initial = AppThemeMode.LIGHT)
            val isOnboarded by preferencesDataStore.isOnboarded.collectAsState(initial = false)

            JssTheme(darkTheme = themeMode == AppThemeMode.DARK) {
                JssNavHost(
                    isOnboarded = isOnboarded,
                    themeMode = themeMode,
                    pendingDeepLink = pendingDeepLink,
                    onConsumeDeepLink = { pendingDeepLink = null },
                    onToggleTheme = { next ->
                        lifecycleScope.launch { preferencesDataStore.setThemeMode(next) }
                    },
                    onRouteChanged = { route ->
                        // Keep FLAG_SECURE enabled on reader, OTP, and device verification screens
                        if (route in setOf("reader", "otp", "device_verification")) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationDeepLink(intent)
    }

    private fun extractNotificationDeepLink(intent: Intent?) {
        val extraRoute = intent?.getStringExtra(JssNotificationManager.EXTRA_ACTION_ROUTE)
        if (!extraRoute.isNullOrBlank()) {
            val notificationId = intent.getStringExtra(JssNotificationManager.EXTRA_NOTIFICATION_ID)
            val bookSlug = intent.getStringExtra(JssNotificationManager.EXTRA_BOOK_SLUG)
            pendingDeepLink = NotificationDeepLink(
                notificationId = notificationId,
                route = extraRoute,
                bookSlug = bookSlug
            )
            return
        }

        val uri = intent?.data
        if (uri != null && uri.scheme.equals("jss", ignoreCase = true)) {
            val host = uri.host?.lowercase().orEmpty()
            val slug = uri.pathSegments.firstOrNull()
            val route = when (host) {
                "book", "book_details" -> if (!slug.isNullOrBlank()) "book_details" else "explore"
                "library" -> "library"
                "explore" -> "explore"
                "wishlist" -> "wishlist"
                "notifications" -> "notifications"
                "profile" -> "profile"
                else -> "home"
            }
            pendingDeepLink = NotificationDeepLink(
                notificationId = null,
                route = route,
                bookSlug = slug
            )
        }
    }
}
