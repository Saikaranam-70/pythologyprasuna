import DeviceCheck
import Foundation
import JSSCore

/// Wraps Apple DeviceCheck `DCAppAttestService` alongside `SecurityIntegrityChecker`.
actor AppAttestManager {

    static let shared = AppAttestManager()
    private let checker = SecurityIntegrityChecker()
    private var cachedKeyId: String?

    func evaluateAttestationStatus() async -> DeviceIntegrityReport {
        let base = checker.evaluateDeviceIntegrity()
        if base.isJailbreakSuspected {
            return base
        }

        if DCAppAttestService.shared.isSupported {
            if cachedKeyId == nil {
                cachedKeyId = try? await generateKey()
            }
            let status = cachedKeyId != nil ? "APP_ATTEST_VERIFIED" : base.attestationLabel
            return DeviceIntegrityReport(
                isJailbreakSuspected: base.isJailbreakSuspected,
                isDebuggerAttached: base.isDebuggerAttached,
                isSimulator: base.isSimulator,
                attestationLabel: status
            )
        }
        return base
    }

    private func generateKey() async throws -> String {
        try await withCheckedThrowingContinuation { continuation in
            DCAppAttestService.shared.generateKey { keyId, error in
                if let keyId {
                    continuation.resume(returning: keyId)
                } else {
                    continuation.resume(throwing: error ?? NSError(domain: "AppAttest", code: -1))
                }
            }
        }
    }
}
