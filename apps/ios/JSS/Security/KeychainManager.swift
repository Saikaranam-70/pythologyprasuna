import Foundation
import JSSCore
import Security

/// Manages Keychain-backed cryptographic secrets (`kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`)
/// and encrypted offline book payloads stored with `FileProtectionType.complete`.
final class KeychainManager: @unchecked Sendable {

    static let shared = KeychainManager()

    private let service = "com.kqm.jss.secure"
    private let accountInstallSecret = "installation_secret"
    private let accountAccessToken = "access_token"
    private let accountRefreshToken = "refresh_token"
    private let accountMasterKey = "books_aes256_master_key"

    private let lock = NSLock()
    private let fileManager = FileManager.default

    private init() {}

    func getOrCreateInstallationSecret() -> String {
        lock.lock()
        defer { lock.unlock() }
        if let existing = readString(account: accountInstallSecret), !existing.isEmpty {
            return existing
        }
        let fresh = UUID().uuidString.lowercased()
        saveString(fresh, account: accountInstallSecret)
        return fresh
    }

    func saveTokens(accessToken: String, refreshToken: String) {
        lock.lock()
        defer { lock.unlock() }
        saveString(accessToken, account: accountAccessToken)
        saveString(refreshToken, account: accountRefreshToken)
    }

    func getAccessToken() -> String? {
        lock.lock()
        defer { lock.unlock() }
        return readString(account: accountAccessToken)
    }

    func getRefreshToken() -> String? {
        lock.lock()
        defer { lock.unlock() }
        return readString(account: accountRefreshToken)
    }

    func saveEncryptedBook(bookId: String, plaintext: Data) throws {
        let keyData = try getOrCreateMasterKeyData()
        let ciphertext = try ProtectedBookCipher.encrypt(plaintext, keyData: keyData)
        let dir = try protectedBooksDirectory()
        let fileUrl = dir.appendingPathComponent("\(sanitizeId(bookId)).enc")
        try ciphertext.write(to: fileUrl, options: [.atomic, .completeFileProtection])
    }

    func readEncryptedBook(bookId: String) -> Data? {
        guard let dir = try? protectedBooksDirectory() else { return nil }
        let fileUrl = dir.appendingPathComponent("\(sanitizeId(bookId)).enc")
        guard let ciphertext = try? Data(contentsOf: fileUrl),
              let keyData = try? getOrCreateMasterKeyData() else {
            return nil
        }
        return try? ProtectedBookCipher.decrypt(ciphertext, keyData: keyData)
    }

    /// Clears active tokens and cached book files while intentionally preserving `installationSecret`
    /// so reinstallation cannot bypass server-side single-device binding.
    func clearSessionAndBooks() {
        lock.lock()
        defer { lock.unlock() }
        deleteItem(account: accountAccessToken)
        deleteItem(account: accountRefreshToken)
        if let dir = try? protectedBooksDirectory() {
            try? fileManager.removeItem(at: dir)
        }
    }

    private func getOrCreateMasterKeyData() throws -> Data {
        lock.lock()
        defer { lock.unlock() }
        if let existing = readData(account: accountMasterKey), existing.count == 32 {
            return existing
        }
        let generated = ProtectedBookCipher.generateSymmetricKeyData()
        saveData(generated, account: accountMasterKey)
        return generated
    }

    private func protectedBooksDirectory() throws -> URL {
        let appSupport = try fileManager.url(
            for: .applicationSupportDirectory,
            in: .userDomainMask,
            appropriateFor: nil,
            create: true
        )
        var dir = appSupport.appendingPathComponent("protected_books", isDirectory: true)
        if !fileManager.fileExists(atPath: dir.path) {
            try fileManager.createDirectory(
                at: dir,
                withIntermediateDirectories: true,
                attributes: [.protectionKey: FileProtectionType.complete]
            )
            var values = URLResourceValues()
            values.isExcludedFromBackup = true
            try? dir.setResourceValues(values)
        }
        return dir
    }

    private func sanitizeId(_ id: String) -> String {
        id.replacingOccurrences(of: "[^a-zA-Z0-9_-]", with: "_", options: .regularExpression)
    }

    private func saveString(_ value: String, account: String) {
        guard let data = value.data(using: .utf8) else { return }
        saveData(data, account: account)
    }

    private func readString(account: String) -> String? {
        guard let data = readData(account: account) else { return nil }
        return String(data: data, encoding: .utf8)
    }

    private func saveData(_ data: Data, account: String) {
        deleteItem(account: account)
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account,
            kSecValueData as String: data,
            kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        ]
        SecItemAdd(query as CFDictionary, nil)
    }

    private func readData(account: String) -> Data? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account,
            kSecReturnData as String: kCFBooleanTrue as Any,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var result: AnyObject?
        let status = SecItemCopyMatching(query as CFDictionary, &result)
        guard status == errSecSuccess else { return nil }
        return result as? Data
    }

    private func deleteItem(account: String) {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account
        ]
        SecItemDelete(query as CFDictionary)
    }
}
