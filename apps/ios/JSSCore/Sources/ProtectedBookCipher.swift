import CryptoKit
import Foundation

public enum ProtectedBookCipherError: Error, Equatable {
    case invalidKeyLength
    case encryptionFailed
    case decryptionFailed
}

/// Pure CryptoKit AES-256-GCM cipher for protecting offline book payloads at rest.
/// The 256-bit key is persisted only in the iOS Keychain (`kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`).
public enum ProtectedBookCipher {

    public static func generateSymmetricKeyData() -> Data {
        let key = SymmetricKey(size: .bits256)
        return key.withUnsafeBytes { Data($0) }
    }

    public static func encrypt(_ plaintext: Data, keyData: Data) throws -> Data {
        guard keyData.count == 32 else { throw ProtectedBookCipherError.invalidKeyLength }
        let key = SymmetricKey(data: keyData)
        let sealed = try AES.GCM.seal(plaintext, using: key)
        guard let combined = sealed.combined else {
            throw ProtectedBookCipherError.encryptionFailed
        }
        return combined
    }

    public static func decrypt(_ ciphertext: Data, keyData: Data) throws -> Data {
        guard keyData.count == 32 else { throw ProtectedBookCipherError.invalidKeyLength }
        let key = SymmetricKey(data: keyData)
        do {
            let box = try AES.GCM.SealedBox(combined: ciphertext)
            return try AES.GCM.open(box, using: key)
        } catch {
            throw ProtectedBookCipherError.decryptionFailed
        }
    }

    public static func sha256Base64(_ data: Data) -> String {
        let digest = SHA256.hash(data: data)
        return Data(digest).base64EncodedString()
    }
}
