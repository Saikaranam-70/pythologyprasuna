package com.kqm.jss.data.remote.dto

data class ApiEnvelope<T>(
    val success: Boolean,
    val data: T?,
    val error: ApiError?
)

data class ApiError(
    val code: String?,
    val message: String?
)

data class OtpRequestDto(val email: String)
data class OtpVerifyDto(val email: String, val otp: String, val deviceId: String? = null)

data class AuthTokenBundleDto(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val authenticated: Boolean,
    val isNewUser: Boolean = false,
    val profileCompleted: Boolean = true
)

data class RegisterDeviceDto(
    val installationSecret: String,
    val platform: String = "ANDROID",
    val deviceModel: String,
    val osVersion: String,
    val appVersion: String,
    val attestationStatus: String,
    val pushToken: String? = null
)

data class RegisterDeviceResultDto(
    val activated: Boolean,
    val conflictDetected: Boolean,
    val deviceId: String?,
    val deviceAccessToken: String?,
    val deviceRefreshToken: String?,
    val existingDeviceModel: String?,
    val existingDeviceLastSeenAt: String?
)

data class ReplacementRequestSubmitDto(
    val installationSecret: String,
    val platform: String = "ANDROID",
    val deviceModel: String,
    val reason: String
)

data class ReplacementRequestItemDto(
    val id: String,
    val requestedDeviceModel: String,
    val reason: String,
    val status: String,
    val reviewNote: String?,
    val createdAt: String
)

data class BookAuthorDto(val id: String, val name: String, val qualifications: String?)
data class BookCategoryDto(val id: String, val slug: String, val name: String, val publishedBookCount: Long = 0)

data class BookDto(
    val id: String,
    val slug: String,
    val title: String,
    val subtitle: String?,
    val authors: List<BookAuthorDto> = emptyList(),
    val categories: List<BookCategoryDto> = emptyList(),
    val publisher: String?,
    val isbn: String?,
    val language: String?,
    val pageCount: Int?,
    val synopsis: String,
    val coverUrl: String?,
    val priceMinor: Long,
    val discountPriceMinor: Long?,
    val currency: String = "INR",
    val ratingAvg: Double = 0.0,
    val reviewCount: Int = 0,
    val isFeatured: Boolean = false,
    val isBestseller: Boolean = false,
    val isNewRelease: Boolean = false,
    val format: String? = "EPUB",
    val googlePlayProductId: String? = null,
    val descriptionHtml: String? = null,
    val highlights: List<String> = emptyList()
) {
    fun resolvedPlaySku(): String {
        val explicit = googlePlayProductId?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        if (explicit != null) return explicit
        val sanitized = slug.lowercase().replace(Regex("[^a-z0-9_.]+"), "_").trim('_')
        return "kqm_book_$sanitized".take(80)
    }
}

data class PagedBooksDto(
    val items: List<BookDto> = emptyList(),
    val page: Int = 1,
    val totalItems: Long = 0
)

data class LibraryItemDto(
    val book: BookDto,
    val percentComplete: Double,
    val currentPage: Int,
    val lastReadAt: String?
)

data class ContentAccessTokenDto(
    val bookId: String,
    val format: String,
    val signedUrl: String,
    val expiresAt: String,
    val sha256: String?,
    val tocJson: String?
)

data class SyncProgressDto(
    val currentLocation: String,
    val currentPage: Int,
    val totalPages: Int,
    val percentComplete: Double,
    val addedReadingSeconds: Long
)

data class UserProfileDto(
    val id: String?,
    val userId: String?,
    val fullName: String?,
    val phone: String?,
    val dateOfBirth: String? = null,
    val contactEmail: String? = null,
    val institutionOrRole: String? = null,
    val country: String?,
    val preferredLanguage: String?,
    val profileCompleted: Boolean = false
)

data class UpdateProfileRequestDto(
    val fullName: String,
    val dateOfBirth: String? = null,
    val contactEmail: String? = null,
    val institutionOrRole: String? = null,
    val phone: String? = null,
    val country: String? = "India",
    val preferredLanguage: String? = "English"
)

data class MobilePurchaseResultDto(
    val orderNumber: String?,
    val bookId: String?,
    val unlocked: Boolean = false
)

data class QuoteRequestDto(
    val bookIds: List<String>,
    val couponCode: String? = null
)

data class OrderQuoteDto(
    val subtotalMinor: Long = 0,
    val discountTotalMinor: Long = 0,
    val taxTotalMinor: Long = 0,
    val grandTotalMinor: Long = 0,
    val currency: String = "INR"
)

data class CreateOrderRequestDto(
    val bookIds: List<String>,
    val couponCode: String? = null,
    val billingAddress: Map<String, String> = mapOf("channel" to "JSS_ANDROID")
)

data class CreateOrderResultDto(
    val orderId: String,
    val orderNumber: String,
    val razorpayOrderId: String?,
    val amountMinor: Long,
    val currency: String
)

data class CompleteTestPaymentRequestDto(
    val orderId: String,
    val paymentMethod: String,
    val outcome: String
)

data class TestGatewayOutcomeDto(
    val orderId: String,
    val orderNumber: String,
    val paymentId: String,
    val paymentMethod: String,
    val status: String,
    val unlocked: Boolean,
    val message: String
)

data class ReviewDto(
    val id: String,
    val bookId: String,
    val bookTitle: String? = null,
    val reviewerName: String = "JSS Reader",
    val verifiedPurchase: Boolean = false,
    val rating: Int = 5,
    val title: String = "",
    val body: String = "",
    val createdAt: String? = null
)

data class SubmitReviewRequestDto(
    val bookId: String,
    val rating: Int,
    val title: String,
    val body: String
)

data class NotificationItemDto(
    val id: String,
    val templateCode: String? = null,
    val category: String = "ANNOUNCEMENT",
    val title: String = "",
    val body: String = "",
    val read: Boolean = false,
    val actionRoute: String? = null,
    val bookSlug: String? = null,
    val createdAt: String? = null
)

data class NotificationFeedDto(
    val unreadCount: Long = 0L,
    val items: List<NotificationItemDto> = emptyList()
)

data class GooglePlayVerifyRequestDto(
    val bookId: String,
    val productId: String,
    val purchaseToken: String,
    val playOrderId: String? = null,
    val packageName: String? = null
)

data class GooglePlayVerifyResultDto(
    val orderId: String? = null,
    val orderNumber: String? = null,
    val bookId: String = "",
    val productId: String = "",
    val unlocked: Boolean = false,
    val pending: Boolean = false,
    val acknowledged: Boolean = false,
    val message: String = ""
)
