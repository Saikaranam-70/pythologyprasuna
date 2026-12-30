package com.kqm.jss

import com.kqm.jss.data.local.PreferencesDataStore
import com.kqm.jss.data.remote.dto.ReplacementRequestItemDto
import com.kqm.jss.data.remote.dto.UpdateProfileRequestDto
import com.kqm.jss.data.remote.dto.UserProfileDto
import com.kqm.jss.domain.repository.AuthOutcome
import com.kqm.jss.domain.repository.JssRepository
import com.kqm.jss.security.CryptoKeystoreManager
import com.kqm.jss.security.DeviceSecurityReport
import com.kqm.jss.security.SecurityIntegrityChecker
import com.kqm.jss.ui.viewmodel.AuthViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repo: JssRepository
    private lateinit var prefs: PreferencesDataStore
    private lateinit var crypto: CryptoKeystoreManager
    private lateinit var checker: SecurityIntegrityChecker

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        repo = mockk(relaxed = true)
        prefs = mockk(relaxed = true)
        crypto = mockk(relaxed = true)
        checker = mockk(relaxed = true)
        every { crypto.getAccessToken() } returns null
        every { checker.evaluateDeviceIntegrity() } returns DeviceSecurityReport(false, false, false, "VERIFIED")
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `otp verify triggers device conflict state when another device is active`() = runTest {
        coEvery { repo.verifyOtpAndBindDevice("doc@example.com", "123456") } returns
            AuthOutcome.DeviceConflict("Pixel 8", "2026-12-08T10:00:00Z")

        val vm = AuthViewModel(repo, prefs, crypto, checker)
        vm.onEmailChange("doc@example.com")
        vm.onOtpChange("123456")
        vm.verifyOtpAndBindDevice()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.deviceConflict)
        assertFalse(vm.uiState.value.isAuthenticated)
        assertEquals("Pixel 8", vm.uiState.value.existingDeviceModel)
    }

    @Test
    fun `submitting device replacement updates replacementSubmitted state`() = runTest {
        val dto = ReplacementRequestItemDto("req-1", "Pixel 9", "Lost old phone", "PENDING", null, "2026-12-09")
        coEvery { repo.submitDeviceReplacement("Lost old phone") } returns Result.success(dto)

        val vm = AuthViewModel(repo, prefs, crypto, checker)
        vm.submitDeviceReplacement("Lost old phone")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.replacementSubmitted)
        assertEquals(1, vm.uiState.value.replacementHistory.size)
    }

    @Test
    fun `production email login rejects non-email input and sends otp for valid email`() = runTest {
        coEvery { repo.requestOtp("reader@pathologyprasuna.com") } returns Result.success(Unit)

        val vm = AuthViewModel(repo, prefs, crypto, checker)
        vm.onEmailChange("7095835048")
        vm.requestOtp()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.otpSent)
        assertNotNull(vm.uiState.value.errorMessage)

        vm.onEmailChange("reader@pathologyprasuna.com")
        vm.requestOtp()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.otpSent)
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `first time user routes to profile completion and submits details cleanly`() = runTest {
        coEvery { repo.verifyOtpAndBindDevice("9876543210", "123456") } returns
            AuthOutcome.Authenticated(deviceId = "dev-new", profileCompleted = false)
        coEvery { repo.fetchProfile() } returns Result.success(
            UserProfileDto("p1", "u1", null, "9876543210", null, null, null, "India", "English", false)
        )
        coEvery { repo.updateCustomerProfile(any<UpdateProfileRequestDto>()) } returns Result.success(
            UserProfileDto("p1", "u1", "Dr. Ananya Rao", "9876543210", "15/08/1998", "ananya@med.edu", "MD Resident", "India", "English", true)
        )

        val vm = AuthViewModel(repo, prefs, crypto, checker)
        vm.onEmailChange("9876543210")
        vm.onOtpChange("123456")
        vm.verifyOtpAndBindDevice()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isAuthenticated)
        assertTrue(vm.uiState.value.needsProfileCompletion)

        vm.submitProfileCompletion("Dr. Ananya Rao", "15/08/1998", "ananya@med.edu", "MD Resident", "India")
        advanceUntilIdle()

        assertFalse(vm.uiState.value.needsProfileCompletion)
        assertEquals("Dr. Ananya Rao", vm.uiState.value.fullName)
    }

    @Test
    fun `unauthenticated login screen never prefills saved reviewer or user email`() = runTest {
        every { crypto.getAccessToken() } returns null
        every { prefs.userEmail } returns flowOf("reviewer@pathologyprasuna.com")

        val vm = AuthViewModel(repo, prefs, crypto, checker)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isAuthenticated)
        assertEquals("", vm.uiState.value.email)
    }
    @Test
    fun successfulDeletionClearsSessionAndShowsReference() = runTest {
        coEvery { repo.requestAccountDeletion("") } returns Result.success("DEL-123")
        val vm = AuthViewModel(repo, prefs, crypto, checker)
        vm.submitAccountDeletionRequest("")
        advanceUntilIdle()
        io.mockk.coVerify(exactly = 1) { repo.logout() }
        assertFalse(vm.uiState.value.isAuthenticated)
        assertEquals("DEL-123", vm.uiState.value.infoMessage)
    }
}
