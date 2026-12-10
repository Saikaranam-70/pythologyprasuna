import Foundation
import JSSCore

/// Persistent local store backed by `FileProtectionType.complete` files in Application Support
/// (for library catalog state, bookmarks, and notes) and `UserDefaults` for non-sensitive preferences.
final class LocalStore: @unchecked Sendable {

    static let shared = LocalStore()

    private let defaults = UserDefaults.standard
    private let fileManager = FileManager.default
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()

    private enum Keys {
        static let themeMode = "kqm_jss_theme_mode"
        static let isOnboarded = "kqm_jss_onboarded"
        static let userEmail = "kqm_jss_user_email"
        static let activeDeviceId = "kqm_jss_active_device_id"
        static let readerPrefs = "kqm_jss_reader_prefs"
        static let wishlistIds = "kqm_jss_wishlist_ids"
    }

    private init() {}

    var themeMode: AppThemeMode {
        get {
            guard let raw = defaults.string(forKey: Keys.themeMode),
                  let mode = AppThemeMode(rawValue: raw) else {
                return .light
            }
            return mode
        }
        set { defaults.set(newValue.rawValue, forKey: Keys.themeMode) }
    }

    var isOnboarded: Bool {
        get { defaults.bool(forKey: Keys.isOnboarded) }
        set { defaults.set(newValue, forKey: Keys.isOnboarded) }
    }

    var userEmail: String? {
        get { defaults.string(forKey: Keys.userEmail) }
        set { defaults.set(newValue, forKey: Keys.userEmail) }
    }

    var activeDeviceId: String? {
        get { defaults.string(forKey: Keys.activeDeviceId) }
        set { defaults.set(newValue, forKey: Keys.activeDeviceId) }
    }

    var readerPreferences: ReaderPreferences {
        get {
            guard let data = defaults.data(forKey: Keys.readerPrefs),
                  let decoded = try? decoder.decode(ReaderPreferences.self, from: data) else {
                return ReaderPreferences()
            }
            return decoded
        }
        set {
            if let data = try? encoder.encode(newValue) {
                defaults.set(data, forKey: Keys.readerPrefs)
            }
        }
    }

    var wishlistBookIds: Set<String> {
        get { Set(defaults.stringArray(forKey: Keys.wishlistIds) ?? []) }
        set { defaults.set(Array(newValue), forKey: Keys.wishlistIds) }
    }

    func loadLibrary() -> [LibraryBookRecord] {
        readProtectedJson([LibraryBookRecord].self, filename: "library.json") ?? []
    }

    func saveLibrary(_ records: [LibraryBookRecord]) {
        writeProtectedJson(records, filename: "library.json")
    }

    func loadBookmarks() -> [ReaderBookmark] {
        readProtectedJson([ReaderBookmark].self, filename: "bookmarks.json") ?? []
    }

    func saveBookmarks(_ items: [ReaderBookmark]) {
        writeProtectedJson(items, filename: "bookmarks.json")
    }

    func loadNotes() -> [ReaderNote] {
        readProtectedJson([ReaderNote].self, filename: "notes.json") ?? []
    }

    func saveNotes(_ items: [ReaderNote]) {
        writeProtectedJson(items, filename: "notes.json")
    }

    func clearUserSessionMetadata() {
        defaults.removeObject(forKey: Keys.userEmail)
        defaults.removeObject(forKey: Keys.activeDeviceId)
        saveLibrary([])
    }

    private func storeDirectory() throws -> URL {
        let appSupport = try fileManager.url(
            for: .applicationSupportDirectory,
            in: .userDomainMask,
            appropriateFor: nil,
            create: true
        )
        var dir = appSupport.appendingPathComponent("jss_store", isDirectory: true)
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

    private func writeProtectedJson<T: Encodable>(_ value: T, filename: String) {
        guard let dir = try? storeDirectory(),
              let data = try? encoder.encode(value) else { return }
        let url = dir.appendingPathComponent(filename)
        try? data.write(to: url, options: [.atomic, .completeFileProtection])
    }

    private func readProtectedJson<T: Decodable>(_ type: T.Type, filename: String) -> T? {
        guard let dir = try? storeDirectory() else { return nil }
        let url = dir.appendingPathComponent(filename)
        guard let data = try? Data(contentsOf: url) else { return nil }
        return try? decoder.decode(type, from: data)
    }
}
