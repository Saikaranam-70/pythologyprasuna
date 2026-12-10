import Foundation

public struct ApiErrorPayload: Codable, Sendable, Equatable {
    public let code: String?
    public let message: String?

    public init(code: String?, message: String?) {
        self.code = code
        self.message = message
    }
}

public struct ApiEnvelope<T: Decodable & Sendable>: Decodable, Sendable {
    public let success: Bool
    public let data: T?
    public let error: ApiErrorPayload?
}

public struct OtpRequestPayload: Encodable, Sendable {
    public let email: String
    public init(email: String) { self.email = email }
}

public struct OtpVerifyPayload: Encodable, Sendable {
    public let email: String
    public let otp: String
    public let deviceId: String?

    public init(email: String, otp: String, deviceId: String? = nil) {
        self.email = email
        self.otp = otp
        self.deviceId = deviceId
    }
}

public struct AuthTokenBundle: Codable, Sendable, Equatable {
    public let accessToken: String
    public let refreshToken: String
    public let userId: String
    public let email: String
    public let authenticated: Bool
}

public struct RegisterDevicePayload: Encodable, Sendable {
    public let installationSecret: String
    public let platform: String
    public let deviceModel: String
    public let osVersion: String
    public let appVersion: String
    public let attestationStatus: String
    public let pushToken: String?

    public init(
        installationSecret: String,
        platform: String = "IOS",
        deviceModel: String,
        osVersion: String,
        appVersion: String,
        attestationStatus: String,
        pushToken: String? = nil
    ) {
        self.installationSecret = installationSecret
        self.platform = platform
        self.deviceModel = deviceModel
        self.osVersion = osVersion
        self.appVersion = appVersion
        self.attestationStatus = attestationStatus
        self.pushToken = pushToken
    }
}

public struct RegisterDeviceResult: Codable, Sendable, Equatable {
    public let activated: Bool
    public let conflictDetected: Bool
    public let deviceId: String?
    public let deviceAccessToken: String?
    public let deviceRefreshToken: String?
    public let existingDeviceModel: String?
    public let existingDeviceLastSeenAt: String?
}

public struct ReplacementRequestPayload: Encodable, Sendable {
    public let installationSecret: String
    public let platform: String
    public let deviceModel: String
    public let reason: String

    public init(
        installationSecret: String,
        platform: String = "IOS",
        deviceModel: String,
        reason: String
    ) {
        self.installationSecret = installationSecret
        self.platform = platform
        self.deviceModel = deviceModel
        self.reason = reason
    }
}

public struct ReplacementRequestItem: Codable, Sendable, Identifiable, Equatable {
    public let id: String
    public let requestedDeviceModel: String
    public let reason: String
    public let status: String
    public let reviewNote: String?
    public let createdAt: String
}

public struct BookAuthorDto: Codable, Sendable, Identifiable, Equatable, Hashable {
    public let id: String
    public let name: String
    public let qualifications: String?
}

public struct BookCategoryDto: Codable, Sendable, Identifiable, Equatable, Hashable {
    public let id: String
    public let slug: String
    public let name: String
    public let publishedBookCount: Int
}

public struct BookDto: Codable, Sendable, Identifiable, Equatable, Hashable {
    public let id: String
    public let slug: String
    public let title: String
    public let subtitle: String?
    public let authors: [BookAuthorDto]
    public let categories: [BookCategoryDto]
    public let publisher: String?
    public let isbn: String?
    public let language: String?
    public let pageCount: Int?
    public let synopsis: String
    public let coverUrl: String?
    public let priceMinor: Int
    public let discountPriceMinor: Int?
    public let currency: String
    public let ratingAvg: Double
    public let reviewCount: Int
    public let isFeatured: Bool
    public let isBestseller: Bool
    public let isNewRelease: Bool
    public let format: String?

    public var effectivePriceInr: Double {
        Double(discountPriceMinor ?? priceMinor) / 100.0
    }

    public var originalPriceInr: Double {
        Double(priceMinor) / 100.0
    }
}

public struct PagedBooksDto: Codable, Sendable {
    public let items: [BookDto]
    public let page: Int
    public let totalItems: Int
}

public struct LibraryItemDto: Codable, Sendable, Identifiable, Equatable {
    public var id: String { book.id }
    public let book: BookDto
    public let percentComplete: Double
    public let currentPage: Int
    public let lastReadAt: String?
}

public struct LibraryBookRecord: Codable, Sendable, Identifiable, Equatable {
    public var id: String { bookId }
    public let bookId: String
    public let slug: String
    public let title: String
    public let authorName: String
    public let format: String
    public let coverUrl: String?
    public let synopsis: String
    public var percentComplete: Double
    public var currentPage: Int
    public var totalPages: Int
    public var lastReadEpochMs: Int64
}

public struct ContentAccessTokenDto: Codable, Sendable, Equatable {
    public let bookId: String
    public let format: String
    public let signedUrl: String
    public let expiresAt: String
    public let sha256: String?
    public let tocJson: String?
}

public struct SyncProgressPayload: Encodable, Sendable {
    public let currentLocation: String
    public let currentPage: Int
    public let totalPages: Int
    public let percentComplete: Double
    public let addedReadingSeconds: Int

    public init(
        currentLocation: String,
        currentPage: Int,
        totalPages: Int,
        percentComplete: Double,
        addedReadingSeconds: Int
    ) {
        self.currentLocation = currentLocation
        self.currentPage = currentPage
        self.totalPages = totalPages
        self.percentComplete = percentComplete
        self.addedReadingSeconds = addedReadingSeconds
    }
}

public struct UserProfileDto: Codable, Sendable, Equatable {
    public let id: String?
    public let userId: String?
    public let fullName: String?
    public let phone: String?
    public let country: String?
    public let preferredLanguage: String?
}

public struct ReaderBookmark: Codable, Sendable, Identifiable, Equatable {
    public let id: String
    public let bookId: String
    public let pageIndex: Int
    public let label: String
    public let excerpt: String?
    public let createdAtEpochMs: Int64
}

public struct ReaderNote: Codable, Sendable, Identifiable, Equatable {
    public let id: String
    public let bookId: String
    public let pageIndex: Int
    public let highlightColor: String
    public let selectedText: String?
    public let noteText: String
    public let createdAtEpochMs: Int64
}

public enum AppThemeMode: String, Codable, CaseIterable, Sendable {
    case light = "LIGHT"
    case dark = "DARK"
}

public enum ReaderColorTheme: String, Codable, CaseIterable, Sendable {
    case light = "LIGHT"
    case sepia = "SEPIA"
    case dark = "DARK"

    public var displayName: String {
        switch self {
        case .light: return "Day"
        case .sepia: return "Sepia"
        case .dark: return "Night"
        }
    }
}

public struct ReaderPreferences: Codable, Sendable, Equatable {
    public var fontSizePt: Double
    public var horizontalMarginPt: Double
    public var lineSpacingMultiplier: Double
    public var colorTheme: ReaderColorTheme

    public init(
        fontSizePt: Double = 18.0,
        horizontalMarginPt: Double = 22.0,
        lineSpacingMultiplier: Double = 1.45,
        colorTheme: ReaderColorTheme = .light
    ) {
        self.fontSizePt = fontSizePt
        self.horizontalMarginPt = horizontalMarginPt
        self.lineSpacingMultiplier = lineSpacingMultiplier
        self.colorTheme = colorTheme
    }
}
