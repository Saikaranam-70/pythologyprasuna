package com.kqm.jss.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kqm.jss.data.local.NotificationPreferences
import com.kqm.jss.data.local.PreferencesDataStore
import com.kqm.jss.data.remote.dto.NotificationItemDto
import com.kqm.jss.domain.repository.JssRepository
import com.kqm.jss.notifications.JssNotificationManager
import com.kqm.jss.notifications.JssNotificationScheduler
import com.kqm.jss.security.CryptoKeystoreManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationsUiState(
    val isLoading: Boolean = false,
    val items: List<NotificationItemDto> = emptyList(),
    val unreadCount: Int = 0,
    val selectedFilter: String = "ALL",
    val errorMessage: String? = null,
    val preferences: NotificationPreferences = NotificationPreferences(),
    val hasSystemPermission: Boolean = true,
    val infoBanner: String? = null
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: JssRepository,
    private val prefs: PreferencesDataStore,
    private val crypto: CryptoKeystoreManager,
    private val notificationManager: JssNotificationManager
) : ViewModel() {

    private val _state = MutableStateFlow(
        NotificationsUiState(hasSystemPermission = notificationManager.hasSystemPermission())
    )
    val state: StateFlow<NotificationsUiState> = _state.asStateFlow()

    private var lastSyncedAtMs = 0L

    init {
        viewModelScope.launch {
            prefs.notificationPreferences.collect { np ->
                _state.update { it.copy(preferences = np) }
            }
        }
        if (!crypto.getAccessToken().isNullOrBlank()) {
            refreshNotifications(force = true, emitSystemPopup = true)
        }
    }

    fun refreshPermissionState() {
        _state.update { it.copy(hasSystemPermission = notificationManager.hasSystemPermission()) }
    }

    fun selectFilter(filter: String) {
        _state.update { it.copy(selectedFilter = filter) }
    }

    fun refreshNotifications(force: Boolean = true, emitSystemPopup: Boolean = true) {
        if (crypto.getAccessToken().isNullOrBlank()) return
        val now = System.currentTimeMillis()
        if (!force && (now - lastSyncedAtMs) < 15_000L) return
        if (_state.value.isLoading && !force) return

        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    hasSystemPermission = notificationManager.hasSystemPermission()
                )
            }
            repository.fetchNotifications()
                .onSuccess { feed ->
                    lastSyncedAtMs = System.currentTimeMillis()
                    val safeItems = feed.items.filter { item ->
                        JssNotificationManager.isUserFacingNotification(
                            templateCode = item.templateCode,
                            title = item.title,
                            body = item.body
                        )
                    }
                    _state.update {
                        it.copy(
                            isLoading = false,
                            items = safeItems,
                            unreadCount = safeItems.count { item -> !item.read },
                            errorMessage = null
                        )
                    }
                    if (emitSystemPopup) {
                        dispatchNewSystemNotifications(safeItems)
                    }
                }
                .onFailure { err ->
                    _state.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    private suspend fun dispatchNewSystemNotifications(items: List<NotificationItemDto>) {
        val np = prefs.notificationPreferences.first()
        if (!np.enabled || !notificationManager.hasSystemPermission()) return

        val seenIds = prefs.seenSystemNotificationIds.first()
        val newlyShown = mutableSetOf<String>()
        for (item in items) {
            if (item.read || item.id in seenIds) continue
            val allowed = when (item.category.uppercase()) {
                "ORDER", "DEVICE" -> np.ordersAndSecurity
                else -> np.newReleases
            }
            if (allowed) {
                notificationManager.showSystemNotification(
                    notificationId = item.id,
                    title = item.title,
                    body = item.body,
                    category = item.category,
                    actionRoute = item.actionRoute ?: "notifications",
                    bookSlug = item.bookSlug,
                    templateCode = item.templateCode
                )
            }
            newlyShown += item.id
        }
        prefs.markSystemNotificationsDelivered(newlyShown)
    }

    fun markRead(notificationId: String) {
        val current = _state.value.items
        val wasUnread = current.any { it.id == notificationId && !it.read }
        if (wasUnread) {
            _state.update { st ->
                val updated = st.items.map { if (it.id == notificationId) it.copy(read = true) else it }
                st.copy(items = updated, unreadCount = (st.unreadCount - 1).coerceAtLeast(0))
            }
        }
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllRead() {
        _state.update { st ->
            st.copy(
                items = st.items.map { it.copy(read = true) },
                unreadCount = 0
            )
        }
        viewModelScope.launch {
            repository.markAllNotificationsRead()
        }
    }

    fun updatePreferences(updated: NotificationPreferences) {
        viewModelScope.launch {
            prefs.updateNotificationPreferences(updated)
            JssNotificationScheduler.updateStudyReminderSchedule(
                context,
                updated.enabled && updated.dailyStudyReminder
            )
            _state.update {
                it.copy(
                    preferences = updated,
                    hasSystemPermission = notificationManager.hasSystemPermission()
                )
            }
        }
    }

    fun sendTestNotification() {
        val hasPerm = notificationManager.hasSystemPermission()
        _state.update { it.copy(hasSystemPermission = hasPerm) }
        if (!hasPerm) {
            _state.update {
                it.copy(infoBanner = "Please allow system notifications first to preview device alerts.")
            }
            return
        }
        val posted = notificationManager.showSystemNotification(
            notificationId = "test-${System.currentTimeMillis()}",
            title = "Knowledge of Quantum Medicine",
            body = "Notifications are active! You will receive new edition alerts, order confirmations, and device updates here.",
            category = "ORDER",
            actionRoute = "notifications"
        )
        _state.update {
            it.copy(
                infoBanner = if (posted) {
                    "Test notification sent to your Android notification shade."
                } else {
                    "Enable notifications in Android system settings to view alerts."
                }
            )
        }
    }

    fun clearBanner() {
        _state.update { it.copy(infoBanner = null) }
    }

    fun resetOnLogout() {
        lastSyncedAtMs = 0L
        _state.update {
            it.copy(items = emptyList(), unreadCount = 0, errorMessage = null, infoBanner = null)
        }
    }
}
