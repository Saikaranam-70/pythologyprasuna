import Foundation
import JSSCore

@MainActor
final class AuthViewModel: ObservableObject {

    @Published var email: String = ""
    @Published var otp: String = ""
    @Published var isLoading: Bool = false
    @Published var otpSent: Bool = false
    @Published var isAuthenticated: Bool = false
    @Published var activeDeviceId: String? = nil
    @Published var deviceConflict: Bool = false
    @Published var existingDeviceModel: String? = nil
    @Published var existingDeviceLastSeenAt: String? = nil
    @Published var replacementSubmitted: Bool = false
    @Published var replacementHistory: [ReplacementRequestItem] = []
    @Published var errorMessage: String? = nil

    private let repository = JssRepository.shared
    private let keychain = KeychainManager.shared
    private let store = LocalStore.shared

    init() {
        let token = keychain.getAccessToken()
        let savedDeviceId = store.activeDeviceId
        self.email = store.userEmail ?? ""
        self.activeDeviceId = savedDeviceId
        self.isAuthenticated = (token != nil && !(token?.isEmpty ?? true) && savedDeviceId != nil)
    }

    func requestOtp() async {
        let trimmed = email.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.contains("@"), trimmed.contains(".") else {
            errorMessage = "Please enter a valid email address."
            return
        }
        isLoading = true
        errorMessage = nil
        do {
            try await repository.requestOtp(email: trimmed)
            otpSent = true
        } catch {
            errorMessage = error.localizedDescription
        }
        isLoading = false
    }

    func verifyOtpAndBindDevice() async {
        let code = otp.trimmingCharacters(in: .whitespacesAndNewlines)
        guard code.count == 6 else {
            errorMessage = "Enter the 6-digit verification code."
            return
        }
        isLoading = true
        errorMessage = nil

        let outcome = await repository.verifyOtpAndBindDevice(email: email, otp: code)
        switch outcome {
        case .authenticated(let deviceId):
            isAuthenticated = true
            activeDeviceId = deviceId
            deviceConflict = false
        case .deviceConflict(let existingModel, let lastSeenAt):
            deviceConflict = true
            existingDeviceModel = existingModel
            existingDeviceLastSeenAt = lastSeenAt
        case .failure(let message):
            errorMessage = message
        }
        isLoading = false
    }

    func submitDeviceReplacement(reason: String) async {
        let trimmed = reason.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 5 else {
            errorMessage = "Please explain why you are switching mobile devices."
            return
        }
        isLoading = true
        errorMessage = nil
        do {
            _ = try await repository.submitDeviceReplacement(reason: trimmed)
            replacementSubmitted = true
            replacementHistory = await repository.fetchReplacementHistory()
        } catch {
            errorMessage = error.localizedDescription
        }
        isLoading = false
    }

    func loadDeviceHistory() async {
        replacementHistory = await repository.fetchReplacementHistory()
    }

    func logout() {
        repository.logout()
        isAuthenticated = false
        otpSent = false
        deviceConflict = false
        activeDeviceId = nil
        otp = ""
        errorMessage = nil
    }
}
