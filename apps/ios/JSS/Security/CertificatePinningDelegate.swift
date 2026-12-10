import CryptoKit
import Foundation
import Security

/// URLSessionDelegate enforcing SPKI SHA-256 certificate pinning in Release builds for `api.pathologyprasunna.com`.
final class CertificatePinningDelegate: NSObject, URLSessionDelegate, Sendable {

    private let pinnedHost = "api.pathologyprasunna.com"
    /// Replace with the verified production leaf & backup CA SPKI SHA-256 hashes before App Store release.
    private let pinnedPublicKeyHashes: Set<String> = [
        "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
    ]
    private let enforcePinning: Bool

    init(enforcePinning: Bool) {
        self.enforcePinning = enforcePinning
        super.init()
    }

    func urlSession(
        _ session: URLSession,
        didReceive challenge: URLAuthenticationChallenge,
        completionHandler: @escaping (URLSession.AuthChallengeDisposition, URLCredential?) -> Void
    ) {
        guard challenge.protectionSpace.authenticationMethod == NSURLAuthenticationMethodServerTrust,
              let serverTrust = challenge.protectionSpace.serverTrust else {
            completionHandler(.performDefaultHandling, nil)
            return
        }

        if !enforcePinning || challenge.protectionSpace.host != pinnedHost {
            completionHandler(.performDefaultHandling, nil)
            return
        }

        var error: CFError?
        guard SecTrustEvaluateWithError(serverTrust, &error) else {
            completionHandler(.cancelAuthenticationChallenge, nil)
            return
        }

        guard let chain = SecTrustCopyCertificateChain(serverTrust) as? [SecCertificate] else {
            completionHandler(.cancelAuthenticationChallenge, nil)
            return
        }

        for cert in chain {
            if let key = SecCertificateCopyKey(cert),
               let keyData = SecKeyCopyExternalRepresentation(key, nil) as Data? {
                let hash = Data(SHA256.hash(data: keyData)).base64EncodedString()
                if pinnedPublicKeyHashes.contains(hash) {
                    completionHandler(.useCredential, URLCredential(trust: serverTrust))
                    return
                }
            }
        }
        completionHandler(.cancelAuthenticationChallenge, nil)
    }
}
