package com.kqm.jss

import android.content.Context
import com.kqm.jss.data.local.NotificationPreferences
import com.kqm.jss.data.local.PreferencesDataStore
import com.kqm.jss.data.remote.dto.NotificationFeedDto
import com.kqm.jss.data.remote.dto.NotificationItemDto
import com.kqm.jss.domain.repository.JssRepository
import com.kqm.jss.notifications.JssNotificationManager
import com.kqm.jss.security.CryptoKeystoreManager
import com.kqm.jss.ui.viewmodel.NotificationsViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var repo: JssRepository
    private lateinit var prefs: PreferencesDataStore
    private lateinit var crypto: CryptoKeystoreManager
    private lateinit var notifManager: JssNotificationManager

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        context = mockk(relaxed = true)
        repo = mockk(relaxed = true)
        prefs = mockk(relaxed = true)
        crypto = mockk(relaxed = true)
        notifManager = mockk(relaxed = true)

        every { prefs.notificationPreferences } returns flowOf(NotificationPreferences())
        every { prefs.seenSystemNotificationIds } returns flowOf(emptySet())
        every { notifManager.hasSystemPermission() } returns true
        every { crypto.getAccessToken() } returns "jwt-token"
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `refresh loads notifications dispatches unseen OS alert and markRead updates unread count`() = runTest {
        val items = listOf(
            NotificationItemDto(
                id = "n-1",
                templateCode = "PURCHASE_CONFIRMED",
                category = "ORDER",
                title = "Book Unlocked",
                body = "Your pathology book is ready",
                read = false,
                actionRoute = "library"
            ),
            NotificationItemDto(
                id = "n-2",
                templateCode = "NEW_BOOK_RELEASE",
                category = "RELEASE",
                title = "New Book",
                body = "Check out the new manual",
                read = true,
                actionRoute = "explore"
            )
        )
        coEvery { repo.fetchNotifications() } returns Result.success(NotificationFeedDto(1L, items))

        val vm = NotificationsViewModel(context, repo, prefs, crypto, notifManager)
        advanceUntilIdle()

        assertEquals(2, vm.state.value.items.size)
        assertEquals(1, vm.state.value.unreadCount)
        verify(exactly = 1) {
            notifManager.showSystemNotification("n-1", "Book Unlocked", "Your pathology book is ready", "ORDER", "library", null)
        }
        verify(exactly = 0) {
            notifManager.showSystemNotification("n-2", any(), any(), any(), any(), any())
        }

        vm.markRead("n-1")
        advanceUntilIdle()

        assertEquals(0, vm.state.value.unreadCount)
        assertTrue(vm.state.value.items.first().read)
        coVerify { repo.markNotificationRead("n-1") }

        vm.resetOnLogout()
        assertFalse(vm.state.value.items.isNotEmpty())
        assertEquals(0, vm.state.value.unreadCount)
    }
}
