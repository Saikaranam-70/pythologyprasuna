package com.kqm.jss.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.jssDataStore by preferencesDataStore(name = "jss_preferences")

enum class AppThemeMode { LIGHT, DARK }
enum class ReaderSurfaceMode { DAY, SEPIA, NIGHT }

data class ReaderSettings(
    val surfaceMode: ReaderSurfaceMode = ReaderSurfaceMode.DAY,
    val fontSizeSp: Int = 18,
    val lineSpacing: Float = 1.55f,
    val marginDp: Int = 20
)

data class NotificationPreferences(
    val enabled: Boolean = true,
    val newReleases: Boolean = true,
    val ordersAndSecurity: Boolean = true,
    val dailyStudyReminder: Boolean = false
)

@Singleton
class PreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_FULL_NAME = stringPreferencesKey("user_full_name")
        val DEVICE_ID = stringPreferencesKey("active_device_id")
        val READER_MODE = stringPreferencesKey("reader_surface_mode")
        val READER_FONT_SIZE = intPreferencesKey("reader_font_size")
        val READER_LINE_SPACING = floatPreferencesKey("reader_line_spacing")
        val READER_MARGIN_DP = intPreferencesKey("reader_margin_dp")

        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val NOTIF_RELEASES = booleanPreferencesKey("notif_releases")
        val NOTIF_ORDERS_SECURITY = booleanPreferencesKey("notif_orders_security")
        val NOTIF_STUDY_REMINDER = booleanPreferencesKey("notif_study_reminder")
        val SEEN_SYSTEM_NOTIF_IDS = stringSetPreferencesKey("seen_system_notif_ids")
    }

    val isOnboarded: Flow<Boolean> = context.jssDataStore.data.map { it[Keys.ONBOARDED] ?: false }

    val themeMode: Flow<AppThemeMode> = context.jssDataStore.data.map {
        if (it[Keys.THEME_MODE] == "DARK") AppThemeMode.DARK else AppThemeMode.LIGHT
    }

    val userEmail: Flow<String?> = context.jssDataStore.data.map { it[Keys.USER_EMAIL] }
    val userFullName: Flow<String?> = context.jssDataStore.data.map { it[Keys.USER_FULL_NAME] }
    val activeDeviceId: Flow<String?> = context.jssDataStore.data.map { it[Keys.DEVICE_ID] }

    val readerSettings: Flow<ReaderSettings> = context.jssDataStore.data.map { prefs ->
        val mode = when (prefs[Keys.READER_MODE]) {
            "SEPIA" -> ReaderSurfaceMode.SEPIA
            "NIGHT" -> ReaderSurfaceMode.NIGHT
            else -> ReaderSurfaceMode.DAY
        }
        ReaderSettings(
            surfaceMode = mode,
            fontSizeSp = prefs[Keys.READER_FONT_SIZE] ?: 18,
            lineSpacing = prefs[Keys.READER_LINE_SPACING] ?: 1.55f,
            marginDp = prefs[Keys.READER_MARGIN_DP] ?: 20
        )
    }

    val notificationPreferences: Flow<NotificationPreferences> = context.jssDataStore.data.map { prefs ->
        NotificationPreferences(
            enabled = prefs[Keys.NOTIF_ENABLED] ?: true,
            newReleases = prefs[Keys.NOTIF_RELEASES] ?: true,
            ordersAndSecurity = prefs[Keys.NOTIF_ORDERS_SECURITY] ?: true,
            dailyStudyReminder = prefs[Keys.NOTIF_STUDY_REMINDER] ?: false
        )
    }

    val seenSystemNotificationIds: Flow<Set<String>> = context.jssDataStore.data.map {
        it[Keys.SEEN_SYSTEM_NOTIF_IDS] ?: emptySet()
    }

    suspend fun setOnboarded(done: Boolean) {
        context.jssDataStore.edit { it[Keys.ONBOARDED] = done }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.jssDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun saveSessionMeta(email: String, deviceId: String) {
        context.jssDataStore.edit {
            it[Keys.USER_EMAIL] = email
            it[Keys.DEVICE_ID] = deviceId
        }
    }

    suspend fun saveFullName(fullName: String) {
        context.jssDataStore.edit {
            it[Keys.USER_FULL_NAME] = fullName
        }
    }

    suspend fun updateReaderSettings(settings: ReaderSettings) {
        context.jssDataStore.edit {
            it[Keys.READER_MODE] = settings.surfaceMode.name
            it[Keys.READER_FONT_SIZE] = settings.fontSizeSp
            it[Keys.READER_LINE_SPACING] = settings.lineSpacing
            it[Keys.READER_MARGIN_DP] = settings.marginDp
        }
    }

    suspend fun updateNotificationPreferences(prefs: NotificationPreferences) {
        context.jssDataStore.edit {
            it[Keys.NOTIF_ENABLED] = prefs.enabled
            it[Keys.NOTIF_RELEASES] = prefs.newReleases
            it[Keys.NOTIF_ORDERS_SECURITY] = prefs.ordersAndSecurity
            it[Keys.NOTIF_STUDY_REMINDER] = prefs.dailyStudyReminder
        }
    }

    suspend fun markSystemNotificationsDelivered(ids: Set<String>) {
        if (ids.isEmpty()) return
        context.jssDataStore.edit { prefs ->
            val current = prefs[Keys.SEEN_SYSTEM_NOTIF_IDS] ?: emptySet()
            // Keep bounded set of most recent 150 IDs
            prefs[Keys.SEEN_SYSTEM_NOTIF_IDS] = (current + ids).toList().takeLast(150).toSet()
        }
    }

    suspend fun clearUserMeta() {
        context.jssDataStore.edit {
            it.remove(Keys.USER_EMAIL)
            it.remove(Keys.USER_FULL_NAME)
            it.remove(Keys.DEVICE_ID)
            it.remove(Keys.SEEN_SYSTEM_NOTIF_IDS)
        }
    }
}
