import Foundation
import JSSCore
import UIKit

enum AuthOutcome: Sendable {
    case authenticated(deviceId: String)
    case deviceConflict(existingModel: String?, lastSeenAt: String?)
    case failure(String)
}

@MainActor
final class JssRepository {

    static let shared = JssRepository()

    private let api = JssApiClient.shared
    private let keychain = KeychainManager.shared
    private let store = LocalStore.shared

    private init() {}

    func requestOtp(email: String) async throws {
        let normalized = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let (_, env): (Int, ApiEnvelope<[String: Bool]>) = try await api.request(
            path: "auth/otp/request",
            method: "POST",
            body: OtpRequestPayload(email: normalized)
        )
        if !env.success {
            throw JssApiError.serverRejected(env.error?.message ?? "Unable to send OTP.")
        }
    }

    func verifyOtpAndBindDevice(email: String, otp: String) async -> AuthOutcome {
        do {
            let normalized = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
            let (_, authEnv): (Int, ApiEnvelope<AuthTokenBundle>) = try await api.request(
                path: "auth/otp/verify",
                method: "POST",
                body: OtpVerifyPayload(email: normalized, otp: otp.trimmingCharacters(in: .whitespacesAndNewlines))
            )
            guard authEnv.success, let bundle = authEnv.data else {
                return .failure(authEnv.error?.message ?? "Invalid or expired OTP.")
            }

            keychain.saveTokens(accessToken: bundle.accessToken, refreshToken: bundle.refreshToken)

            let installSecret = keychain.getOrCreateInstallationSecret()
            let integrity = await AppAttestManager.shared.evaluateAttestationStatus()
            let modelName = await currentDeviceDisplayName()
            let osVersion = "iOS \(UIDevice.current.systemVersion)"
            let appVersion = (Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String) ?? "1.0.0"

            let regPayload = RegisterDevicePayload(
                installationSecret: installSecret,
                platform: "IOS",
                deviceModel: modelName,
                osVersion: osVersion,
                appVersion: appVersion,
                attestationStatus: integrity.attestationLabel
            )

            let (status, regEnv): (Int, ApiEnvelope<RegisterDeviceResult>) = try await api.request(
                path: "devices/register",
                method: "POST",
                body: regPayload,
                bearerToken: bundle.accessToken
            )

            if status == 409 {
                return .deviceConflict(
                    existingModel: regEnv.data?.existingDeviceModel,
                    lastSeenAt: regEnv.data?.existingDeviceLastSeenAt
                )
            }

            if regEnv.success, let data = regEnv.data, data.activated {
                if let access = data.deviceAccessToken, let refresh = data.deviceRefreshToken {
                    keychain.saveTokens(accessToken: access, refreshToken: refresh)
                }
                let deviceId = data.deviceId ?? ""
                store.userEmail = bundle.email
                store.activeDeviceId = deviceId
                return .authenticated(deviceId: deviceId)
            }
            return .failure(regEnv.error?.message ?? "Device activation failed.")
        } catch {
            return .failure(error.localizedDescription)
        }
    }

    func submitDeviceReplacement(reason: String) async throws -> ReplacementRequestItem {
        let installSecret = keychain.getOrCreateInstallationSecret()
        let modelName = await currentDeviceDisplayName()
        let payload = ReplacementRequestPayload(
            installationSecret: installSecret,
            platform: "IOS",
            deviceModel: modelName,
            reason: reason.trimmingCharacters(in: .whitespacesAndNewlines)
        )
        let (_, env): (Int, ApiEnvelope<ReplacementRequestItem>) = try await api.request(
            path: "devices/replacement-requests",
            method: "POST",
            body: payload,
            bearerToken: keychain.getAccessToken()
        )
        guard env.success, let item = env.data else {
            throw JssApiError.serverRejected(env.error?.message ?? "Unable to submit replacement request.")
        }
        return item
    }

    func fetchReplacementHistory() async -> [ReplacementRequestItem] {
        do {
            let (_, env): (Int, ApiEnvelope<[ReplacementRequestItem]>) = try await api.request(
                path: "devices/replacement-requests",
                bearerToken: keychain.getAccessToken()
            )
            return env.data ?? []
        } catch {
            return []
        }
    }

    func fetchCatalog(
        query: String? = nil,
        categorySlug: String? = nil,
        featured: Bool? = nil,
        bestseller: Bool? = nil,
        newRelease: Bool? = nil
    ) async -> [BookDto] {
        var items: [URLQueryItem] = []
        if let query, !query.isEmpty { items.append(URLQueryItem(name: "q", value: query)) }
        if let categorySlug, !categorySlug.isEmpty { items.append(URLQueryItem(name: "category", value: categorySlug)) }
        if let featured { items.append(URLQueryItem(name: "featured", value: featured ? "true" : "false")) }
        if let bestseller { items.append(URLQueryItem(name: "bestseller", value: bestseller ? "true" : "false")) }
        if let newRelease { items.append(URLQueryItem(name: "newRelease", value: newRelease ? "true" : "false")) }

        do {
            let (_, env): (Int, ApiEnvelope<PagedBooksDto>) = try await api.request(
                path: "books",
                queryItems: items,
                bearerToken: keychain.getAccessToken()
            )
            return env.data?.items ?? []
        } catch {
            return []
        }
    }

    func fetchCategories() async -> [BookCategoryDto] {
        do {
            let (_, env): (Int, ApiEnvelope<[BookCategoryDto]>) = try await api.request(
                path: "categories",
                bearerToken: keychain.getAccessToken()
            )
            return env.data ?? []
        } catch {
            return []
        }
    }

    func refreshLibrary() async -> [LibraryBookRecord] {
        do {
            let (_, env): (Int, ApiEnvelope<[LibraryItemDto]>) = try await api.request(
                path: "library",
                bearerToken: keychain.getAccessToken()
            )
            guard let items = env.data else { return store.loadLibrary() }
            let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
            let records = items.map { item in
                let authorNames = item.book.authors.map(\.name).joined(separator: ", ")
                return LibraryBookRecord(
                    bookId: item.book.id,
                    slug: item.book.slug,
                    title: item.book.title,
                    authorName: authorNames.isEmpty ? "Dr. Siva Kumar" : authorNames,
                    format: item.book.format ?? "EPUB",
                    coverUrl: item.book.coverUrl,
                    synopsis: item.book.synopsis,
                    percentComplete: item.percentComplete,
                    currentPage: item.currentPage,
                    totalPages: max(1, item.book.pageCount ?? 1),
                    lastReadEpochMs: nowMs
                )
            }
            store.saveLibrary(records)
            return records
        } catch {
            return store.loadLibrary()
        }
    }

    /// Always checks server-side entitlement & active single-device status via `/library/{bookId}/access-token`
    /// before unlocking or downloading protected content.
    func fetchProtectedBookBytes(bookId: String) async throws -> (format: String, data: Data) {
        let token = keychain.getAccessToken()
        let (_, accessEnv): (Int, ApiEnvelope<ContentAccessTokenDto>) = try await api.request(
            path: "library/\(bookId)/access-token",
            method: "POST",
            bearerToken: token
        )
        guard accessEnv.success, let access = accessEnv.data else {
            throw JssApiError.serverRejected(accessEnv.error?.message ?? "Book entitlement or active device verification failed.")
        }

        if let cached = keychain.readEncryptedBook(bookId: bookId) {
            return (access.format, cached)
        }

        let payload = try await api.downloadRawBytes(from: access.signedUrl, bearerToken: token)
        try keychain.saveEncryptedBook(bookId: bookId, plaintext: payload)
        return (access.format, payload)
    }

    func syncReadingProgress(bookId: String, page: Int, totalPages: Int, elapsedSeconds: Int) async {
        let safeTotal = max(1, totalPages)
        let pct = min(100.0, max(0.0, (Double(page) / Double(safeTotal)) * 100.0))

        var local = store.loadLibrary()
        if let idx = local.firstIndex(where: { $0.bookId == bookId }) {
            local[idx].currentPage = page
            local[idx].totalPages = safeTotal
            local[idx].percentComplete = pct
            local[idx].lastReadEpochMs = Int64(Date().timeIntervalSince1970 * 1000)
            store.saveLibrary(local)
        }

        let payload = SyncProgressPayload(
            currentLocation: "page:\(page)",
            currentPage: page,
            totalPages: safeTotal,
            percentComplete: pct,
            addedReadingSeconds: elapsedSeconds
        )
        _ = try? await api.request(
            path: "reading/\(bookId)/progress",
            method: "PUT",
            body: payload,
            bearerToken: keychain.getAccessToken()
        ) as (Int, ApiEnvelope<[String: String]>)
    }

    func logout() {
        keychain.clearSessionAndBooks()
        store.clearUserSessionMetadata()
    }

    private func currentDeviceDisplayName() async -> String {
        "Apple \(UIDevice.current.model)"
    }
}
