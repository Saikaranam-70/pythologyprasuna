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
            notifManager.showSystemNotification("n-1", "Book Unlocked", "Your pathology book is ready", "ORDER", "library", null, "PURCHASE_CONFIRMED")
        }
        verify(exactly = 0) {
            notifManager.showSystemNotification("n-2", any(), any(), any(), any(), any(), any())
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

    @Test
    fun `otp and mfa items are stripped from both in-app feed and OS notification tray`() = runTest {
        val items = listOf(
            NotificationItemDto(
                id = "otp-1",
                templateCode = "LOGIN_OTP",
                category = "ANNOUNCEMENT",
                title = "Your Knowledge of Quantum Medicine Verification Code",
                body = "Your single-use verification code is: 482910. Do not share this code.",
                read = false,
                actionRoute = "notifications"
            ),
            NotificationItemDto(
                id = "otp-2",
                templateCode = "ANNOUNCEMENT",
                category = "ANNOUNCEMENT",
                title = "Verification Code",
                body = "Your verification code is: 112233. Do not share this code.",
                read = false,
                actionRoute = "notifications"
            ),
            NotificationItemDto(
                id = "rel-1",
                templateCode = "NEW_BOOK_RELEASE",
                category = "RELEASE",
                title = "New Edition Published",
                body = "Explore Dr. Siva Kumar's latest handbook.",
                read = false,
                actionRoute = "explore"
            )
        )
        coEvery { repo.fetchNotifications() } returns Result.success(NotificationFeedDto(3L, items))

        val vm = NotificationsViewModel(context, repo, prefs, crypto, notifManager)
        advanceUntilIdle()

        assertEquals(listOf("rel-1"), vm.state.value.items.map { it.id })
        assertEquals(1, vm.state.value.unreadCount)
        verify(exactly = 0) {
            notifManager.showSystemNotification("otp-1", any(), any(), any(), any(), any(), any())
            notifManager.showSystemNotification("otp-2", any(), any(), any(), any(), any(), any())
        }
        verify(exactly = 1) {
            notifManager.showSystemNotification("rel-1", "New Edition Published", "Explore Dr. Siva Kumar's latest handbook.", "RELEASE", "explore", null, "NEW_BOOK_RELEASE")
        }
        assertFalse(JssNotificationManager.isUserFacingNotification("LOGIN_OTP", "Code", "123456"))
        assertFalse(JssNotificationManager.isUserFacingNotification(null, "Verification Code", "Do not share this code"))
        assertTrue(JssNotificationManager.isUserFacingNotification("PURCHASE_CONFIRMED", "Order Confirmed", "Book unlocked in My Library"))
    }
}
