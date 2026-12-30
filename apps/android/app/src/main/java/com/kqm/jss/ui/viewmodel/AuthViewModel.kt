package com.kqm.jss.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kqm.jss.data.local.PreferencesDataStore
import com.kqm.jss.data.remote.dto.ReplacementRequestItemDto
import com.kqm.jss.data.remote.dto.UpdateProfileRequestDto
import com.kqm.jss.domain.repository.AuthOutcome
import com.kqm.jss.domain.repository.JssRepository
import com.kqm.jss.security.CryptoKeystoreManager
import com.kqm.jss.security.DeviceSecurityReport
import com.kqm.jss.security.SecurityIntegrityChecker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val email: String = "",
    val fullName: String = "",
    val dateOfBirth: String = "",
    val contactEmail: String = "",
    val institutionOrRole: String = "",
    val otp: String = "",
    val isLoading: Boolean = false,
    val otpSent: Boolean = false,
    val isAuthenticated: Boolean = false,
    val needsProfileCompletion: Boolean = false,
    val deviceConflict: Boolean = false,
    val existingDeviceModel: String? = null,
    val existingDeviceLastSeen: String? = null,
    val replacementSubmitted: Boolean = false,
    val replacementHistory: List<ReplacementRequestItemDto> = emptyList(),
    val securityReport: DeviceSecurityReport? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val deletionSubmittedMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: JssRepository,
    private val prefs: PreferencesDataStore,
    private val crypto: CryptoKeystoreManager,
    private val integrityChecker: SecurityIntegrityChecker
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(
            isAuthenticated = !crypto.getAccessToken().isNullOrBlank(),
            securityReport = integrityChecker.evaluateDeviceIntegrity()
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.userEmail.collect { savedEmail ->
                // Restore signed-in email only for authenticated Profile/Library screens; never pre-fill login input
                if (!savedEmail.isNullOrBlank()) {
                    _uiState.update { state ->
                        if (state.isAuthenticated && state.email.isBlank()) {
                            state.copy(email = savedEmail)
                        } else {
                            state
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            prefs.userFullName.collect { savedName ->
                if (!savedName.isNullOrBlank()) {
                    _uiState.update { it.copy(fullName = savedName) }
                }
            }
        }
        if (!crypto.getAccessToken().isNullOrBlank()) {
            loadProfile()
        }
    }

    fun loadProfile() {
        viewModelScope.launch {
            repository.fetchProfile().onSuccess { profile ->
                val incomplete = !profile.profileCompleted && profile.fullName.isNullOrBlank()
                _uiState.update {
                    it.copy(
                        fullName = profile.fullName ?: it.fullName,
                        dateOfBirth = profile.dateOfBirth ?: it.dateOfBirth,
                        contactEmail = profile.contactEmail ?: it.contactEmail,
                        institutionOrRole = profile.institutionOrRole ?: it.institutionOrRole,
                        needsProfileCompletion = incomplete
                    )
                }
            }
        }
    }

    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, errorMessage = null) }
    fun onOtpChange(v: String) = _uiState.update { it.copy(otp = v.filter(Char::isDigit).take(6), errorMessage = null) }

    fun requestOtp() {
        if (_uiState.value.isLoading) return
        val raw = _uiState.value.email.trim().lowercase()
        val isValidEmail = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(raw)
        if (!isValidEmail) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid email address.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.requestOtp(raw)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            otpSent = true,
                            infoMessage = "Verification code sent to $raw"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun verifyOtpAndBindDevice() {
        val state = _uiState.value
        if (state.otp.length != 6) {
            _uiState.update { it.copy(errorMessage = "Enter the 6-digit verification code.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.verifyOtpAndBindDevice(state.email, state.otp)) {
                is AuthOutcome.Authenticated -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = true,
                            needsProfileCompletion = !res.profileCompleted,
                            deviceConflict = false
                        )
                    }
                    loadProfile()
                }
                is AuthOutcome.DeviceConflict -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            deviceConflict = true,
                            existingDeviceModel = res.existingModel,
                            existingDeviceLastSeen = res.lastSeenAt
                        )
                    }
                }
                is AuthOutcome.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
                AuthOutcome.OtpSent -> Unit
            }
        }
    }

    fun submitDeviceReplacement(reason: String) {
        if (reason.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please provide a reason for device transfer.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.submitDeviceReplacement(reason.trim())
                .onSuccess { item ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            replacementSubmitted = true,
                            replacementHistory = listOf(item) + it.replacementHistory,
                            infoMessage = "Request submitted to Admin Panel for review."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun loadDeviceHistory() {
        viewModelScope.launch {
            val items = repository.fetchReplacementHistory()
            _uiState.update { it.copy(replacementHistory = items) }
        }
    }

    fun submitAccountDeletionRequest(reason: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, deletionSubmittedMessage = null) }
            repository.requestAccountDeletion(reason)
                .onSuccess { msg ->
                    repository.logout()
                    _uiState.value = AuthUiState(infoMessage = msg)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
        }
    }

    fun submitProfileCompletion(
        fullName: String,
        dateOfBirth: String,
        contactEmail: String,
        institutionOrRole: String,
        country: String = "India"
    ) {
        val trimmedName = fullName.trim()
        if (trimmedName.length < 2) {
            _uiState.update { it.copy(errorMessage = "Please enter your full name to continue.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val identifier = _uiState.value.email.trim()
            val phoneVal = if (!identifier.contains("@")) identifier else null
            val resolvedEmail = contactEmail.trim().ifBlank { if (identifier.contains("@")) identifier else "" }
            repository.updateCustomerProfile(
                UpdateProfileRequestDto(
                    fullName = trimmedName,
                    dateOfBirth = dateOfBirth.trim().ifBlank { null },
                    contactEmail = resolvedEmail.ifBlank { null },
                    institutionOrRole = institutionOrRole.trim().ifBlank { null },
                    phone = phoneVal,
                    country = country.trim().ifBlank { "India" }
                )
            ).onSuccess { saved ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        fullName = saved.fullName ?: trimmedName,
                        dateOfBirth = saved.dateOfBirth ?: dateOfBirth,
                        contactEmail = saved.contactEmail ?: resolvedEmail,
                        institutionOrRole = saved.institutionOrRole ?: institutionOrRole,
                        needsProfileCompletion = false,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Could not save profile.") }
            }
        }
    }

    fun markOnboarded() {
        viewModelScope.launch { prefs.setOnboarded(true) }
    }

    fun resetOtpStep() {
        _uiState.update { it.copy(otpSent = false, otp = "", errorMessage = null) }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = AuthUiState(
                otpSent = false,
                securityReport = integrityChecker.evaluateDeviceIntegrity()
            )
        }
    }
}
