package com.kqm.jss.domain.repository

import android.os.Build
import com.kqm.jss.BuildConfig
import com.kqm.jss.data.local.*
import com.kqm.jss.data.remote.JssApiService
import com.kqm.jss.data.remote.dto.*
import com.kqm.jss.security.CryptoKeystoreManager
import com.kqm.jss.security.SecurityIntegrityChecker
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.HttpException
import java.io.EOFException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthOutcome {
    data object OtpSent : AuthOutcome
    data class Authenticated(val deviceId: String, val profileCompleted: Boolean = true) : AuthOutcome
    data class DeviceConflict(val existingModel: String?, val lastSeenAt: String?) : AuthOutcome
    data class Error(val message: String) : AuthOutcome
}

@Singleton
class JssRepository @Inject constructor(
    private val api: JssApiService,
    private val libraryDao: LibraryDao,
    private val prefs: PreferencesDataStore,
    private val crypto: CryptoKeystoreManager,
    private val integrityChecker: SecurityIntegrityChecker,
    private val okHttpClient: OkHttpClient
) {
    val observeLibrary: Flow<List<LibraryBookEntity>> = libraryDao.observeLibrary()
    val observeAllBookmarks: Flow<List<BookmarkEntity>> = libraryDao.observeAllBookmarks()
    fun observeBookBookmarks(bookId: String) = libraryDao.observeBookmarks(bookId)
    fun observeBookNotes(bookId: String) = libraryDao.observeNotes(bookId)

    suspend fun requestOtp(email: String): Result<Unit> = runCatching {
        val res = api.requestOtp(OtpRequestDto(email.trim().lowercase()))
        if (!res.success) error(res.error?.message ?: "Failed to send OTP")
    }.recoverCatching { ex ->
        error(friendlyError(ex))
    }

    suspend fun verifyOtpAndBindDevice(email: String, otp: String): AuthOutcome {
        return try {
            val authRes = api.verifyOtp(OtpVerifyDto(email.trim().lowercase(), otp.trim()))
            if (!authRes.success || authRes.data == null) {
                return AuthOutcome.Error(authRes.error?.message ?: "OTP verification failed")
            }
            crypto.saveTokens(authRes.data.accessToken, authRes.data.refreshToken)

            val installSecret = crypto.getOrCreateInstallationSecret()
            val report = integrityChecker.evaluateDeviceIntegrity()
            val regResponse = api.registerDevice(
                RegisterDeviceDto(
                    installationSecret = installSecret,
                    platform = "ANDROID",
                    deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
                    osVersion = "Android ${Build.VERSION.RELEASE}",
                    appVersion = BuildConfig.VERSION_NAME,
                    attestationStatus = report.attestationLabel
                )
            )

            if (regResponse.code() == 409) {
                val parsedConflict = regResponse.errorBody()?.string()?.let { json ->
                    runCatching {
                        val type = object : TypeToken<ApiEnvelope<RegisterDeviceResultDto>>() {}.type
                        Gson().fromJson<ApiEnvelope<RegisterDeviceResultDto>>(json, type)?.data
                    }.getOrNull()
                }
                return AuthOutcome.DeviceConflict(
                    existingModel = parsedConflict?.existingDeviceModel,
                    lastSeenAt = parsedConflict?.existingDeviceLastSeenAt
                )
            }

            val body = regResponse.body()
            if (regResponse.isSuccessful && body?.success == true && body.data?.activated == true) {
                val data = body.data
                if (data.deviceAccessToken != null && data.deviceRefreshToken != null) {
                    crypto.saveTokens(data.deviceAccessToken, data.deviceRefreshToken)
                }
                val deviceId = data.deviceId ?: ""
                prefs.saveSessionMeta(authRes.data.email, deviceId)
                AuthOutcome.Authenticated(deviceId, authRes.data.profileCompleted)
            } else {
                AuthOutcome.Error(body?.error?.message ?: "Device registration failed")
            }
        } catch (ex: Exception) {
            AuthOutcome.Error(friendlyError(ex))
        }
    }

    private fun friendlyError(ex: Throwable): String {
        if (ex is HttpException) {
            val raw = runCatching { ex.response()?.errorBody()?.string() }.getOrNull()
            if (!raw.isNullOrBlank()) {
                val parsed = runCatching {
                    val type = object : TypeToken<ApiEnvelope<Any>>() {}.type
                    Gson().fromJson<ApiEnvelope<Any>>(raw, type)?.error?.message
                }.getOrNull()
                if (!parsed.isNullOrBlank()) return parsed
            }
            if (ex.code() == 401) {
                return "Session expired. Please sign out (Profile -> Settings) and sign in again with 7095835048."
            }
            if (ex.code() == 429) {
                return "Too many requests right now. Please wait 30 seconds and try again."
            }
            return "Server returned error (${ex.code()})."
        }
        if (ex is EOFException || ex is ConnectException || ex is UnknownHostException || ex is SocketTimeoutException ||
            ex.message?.contains("unexpected end of stream", ignoreCase = true) == true
        ) {
            return "Unable to reach the JSS publishing backend (${BuildConfig.API_BASE_URL}). Please ensure the backend server is running."
        }
        return ex.message ?: "Network error. Please try again."
    }

    suspend fun submitDeviceReplacement(reason: String): Result<ReplacementRequestItemDto> = runCatching {
        val installSecret = crypto.getOrCreateInstallationSecret()
        val res = api.submitReplacement(
            ReplacementRequestSubmitDto(
                installationSecret = installSecret,
                platform = "ANDROID",
                deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
                reason = reason
            )
        )
        if (!res.success || res.data == null) error(res.error?.message ?: "Request failed")
        res.data
    }

    suspend fun fetchReplacementHistory(): List<ReplacementRequestItemDto> =
        runCatching { api.getReplacementRequests().data ?: emptyList() }.getOrDefault(emptyList())

    suspend fun fetchProfile(): Result<UserProfileDto> = runCatching {
        val res = api.getProfile()
        if (!res.success || res.data == null) error(res.error?.message ?: "Unable to load profile")
        res.data.fullName?.takeIf { it.isNotBlank() }?.let { prefs.saveFullName(it) }
        res.data
    }.recoverCatching { ex -> error(friendlyError(ex)) }

    suspend fun updateCustomerProfile(req: UpdateProfileRequestDto): Result<UserProfileDto> = runCatching {
        val res = api.updateProfile(req)
        if (!res.success || res.data == null) error(res.error?.message ?: "Unable to save profile")
        res.data.fullName?.takeIf { it.isNotBlank() }?.let { prefs.saveFullName(it) }
        res.data
    }.recoverCatching { ex -> error(friendlyError(ex)) }

    suspend fun fetchWishlistIds(): Set<String> = runCatching {
        val items = api.getWishlist().data ?: emptyList()
        items.mapNotNull { it["bookId"]?.toString() }.toSet()
    }.getOrDefault(emptySet())

    suspend fun setBookWishlisted(bookId: String, wishlisted: Boolean): Result<Boolean> = runCatching {
        val res = if (wishlisted) api.addWishlist(bookId) else api.removeWishlist(bookId)
        if (!res.success) error(res.error?.message ?: "Unable to update wishlist")
        wishlisted
    }.recoverCatching { ex -> error(friendlyError(ex)) }

    suspend fun fetchCatalog(
        q: String? = null,
        category: String? = null,
        featured: Boolean? = null,
        bestseller: Boolean? = null,
        newRelease: Boolean? = null
    ): List<BookDto> = runCatching {
        api.getBooks(q, category, featured, bestseller, newRelease).data?.items ?: emptyList()
    }.getOrDefault(emptyList())

    suspend fun fetchCategories(): List<BookCategoryDto> =
        runCatching { api.getCategories().data ?: emptyList() }.getOrDefault(emptyList())

    suspend fun fetchBookReviews(bookId: String): List<ReviewDto> =
        runCatching { api.getBookReviews(bookId).data ?: emptyList() }.getOrDefault(emptyList())

    suspend fun submitBookReview(
        bookId: String,
        rating: Int,
        title: String,
        body: String
    ): Result<ReviewDto> = runCatching {
        val res = api.submitReview(SubmitReviewRequestDto(bookId, rating, title.trim(), body.trim()))
        if (!res.success || res.data == null) {
            error(res.error?.message ?: "Unable to submit review")
        }
        res.data
    }.recoverCatching { ex -> error(friendlyError(ex)) }

    suspend fun calculateOrderQuote(bookId: String, couponCode: String?): Result<OrderQuoteDto> = runCatching {
        val res = api.calculateOrderQuote(QuoteRequestDto(listOf(bookId), couponCode?.takeIf { it.isNotBlank() }))
        if (!res.success || res.data == null) {
            error(res.error?.message ?: "Unable to calculate quote")
        }
        res.data
    }.recoverCatching { ex -> error(friendlyError(ex)) }

    suspend fun createPendingOrder(bookId: String, couponCode: String?): Result<CreateOrderResultDto> = runCatching {
        val res = api.createOrder(
            UUID.randomUUID().toString(),
            CreateOrderRequestDto(listOf(bookId), couponCode?.takeIf { it.isNotBlank() })
        )
        if (!res.success || res.data == null) {
            error(res.error?.message ?: "Unable to create order")
        }
        res.data
    }.recoverCatching { ex -> error(friendlyError(ex)) }

    suspend fun completeTestGatewayPayment(
        orderId: String,
        paymentMethod: String,
        outcome: String
    ): Result<TestGatewayOutcomeDto> = runCatching {
        val res = api.completeTestGatewayPayment(CompleteTestPaymentRequestDto(orderId, paymentMethod, outcome))
        if (!res.success || res.data == null) {
            error(res.error?.message ?: "Gateway transaction failed")
        }
        if (res.data.unlocked) {
            refreshLibrary()
        }
        res.data
    }.recoverCatching { ex -> error(friendlyError(ex)) }

    suspend fun verifyGooglePlayPurchase(
        bookId: String,
        productId: String,
        purchaseToken: String,
        playOrderId: String?,
        packageName: String
    ): Result<GooglePlayVerifyResultDto> = runCatching {
        val res = api.verifyGooglePlayPurchase(
            GooglePlayVerifyRequestDto(
                bookId = bookId,
                productId = productId,
                purchaseToken = purchaseToken,
                playOrderId = playOrderId,
                packageName = packageName
            )
        )
        if (!res.success || res.data == null) {
            error(res.error?.message ?: "Unable to verify Google Play purchase")
        }
        if (res.data.unlocked) {
            refreshLibrary()
        }
        res.data
    }.recoverCatching { ex -> error(friendlyError(ex)) }

    suspend fun purchaseBookInApp(bookId: String): Result<MobilePurchaseResultDto> = runCatching {
        val res = api.purchaseBookInApp(UUID.randomUUID().toString(), mapOf("bookId" to bookId))
        if (!res.success || res.data == null || !res.data.unlocked) {
            error(res.error?.message ?: "Purchase could not be completed")
        }
        refreshLibrary()
        res.data
    }.recoverCatching { ex ->
        error(friendlyError(ex))
    }

    suspend fun refreshLibrary(): List<LibraryBookEntity> {
        val remote = runCatching { api.getMyLibrary().data ?: emptyList() }.getOrDefault(emptyList())
        if (remote.isNotEmpty()) {
            val entities = remote.map { item ->
                LibraryBookEntity(
                    bookId = item.book.id,
                    slug = item.book.slug,
                    title = item.book.title,
                    authorName = item.book.authors.joinToString { it.name }.ifBlank { "Dr. Siva Kumar" },
                    format = item.book.format ?: "PDF",
                    coverUrl = item.book.coverUrl,
                    synopsis = item.book.synopsis,
                    percentComplete = item.percentComplete,
                    currentPage = item.currentPage,
                    totalPages = item.book.pageCount ?: 1,
                    lastReadEpochMs = System.currentTimeMillis()
                )
            }
            libraryDao.clearAllBooks()
            libraryDao.upsertBooks(entities)
            return entities
        }
        libraryDao.clearAllBooks()
        return emptyList()
    }

    suspend fun fetchProtectedBookBytes(bookId: String): Result<Pair<String, ByteArray>> = withContext(Dispatchers.IO) {
        runCatching {
            val cached = crypto.readEncryptedBook(bookId)
            val access = api.requestContentAccess(bookId)
            if (!access.success || access.data == null) {
                error(access.error?.message ?: "Entitlement or active device verification failed")
            }
            val tokenData = access.data
            if (cached != null) {
                return@runCatching tokenData.format to cached
            }
            val resolvedSignedUrl = if (
                tokenData.signedUrl.contains("/api/v1/library/") &&
                tokenData.signedUrl.contains("dev-content")
            ) {
                val baseOrigin = BuildConfig.API_BASE_URL.substringBefore("/api/").trimEnd('/')
                val suffix = "/api/v1/library/" + tokenData.signedUrl.substringAfter("/api/v1/library/")
                baseOrigin + suffix
            } else {
                tokenData.signedUrl
            }
            val req = Request.Builder().url(resolvedSignedUrl).get().build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Secure download failed (${resp.code})")
                val bytes = resp.body?.bytes() ?: error("Empty book payload")
                crypto.saveEncryptedBook(bookId, bytes)
                tokenData.format to bytes
            }
        }
    }

    suspend fun saveProgress(bookId: String, page: Int, totalPages: Int, elapsedSec: Long) {
        val safeTotal = totalPages.coerceAtLeast(1)
        val pct = ((page.toDouble() / safeTotal.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        libraryDao.updateProgress(bookId, page, safeTotal, pct, System.currentTimeMillis())
        runCatching {
            api.syncProgress(bookId, SyncProgressDto("page:$page", page, safeTotal, pct, elapsedSec))
        }
    }

    suspend fun addBookmark(bookId: String, page: Int, label: String) {
        libraryDao.insertBookmark(
            BookmarkEntity(
                id = UUID.randomUUID().toString(),
                bookId = bookId,
                location = "page:$page",
                label = label,
                excerpt = null,
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun addNote(bookId: String, page: Int, noteText: String, selectedText: String? = null) {
        libraryDao.insertNote(
            NoteEntity(
                id = UUID.randomUUID().toString(),
                bookId = bookId,
                location = "page:$page",
                selectedText = selectedText,
                highlightColor = "GOLD",
                noteText = noteText,
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun requestAccountDeletion(reason: String): Result<String> {
        return try {
            val res = api.requestAccountDeletion(mapOf("reason" to reason.ifBlank { "Requested in JSS Android app" }))
            if (res.success && res.data != null) {
                val ref = res.data["referenceId"]?.toString() ?: "DEL-LOGGED"
                val msg = res.data["message"]?.toString() ?: "Deletion request submitted."
                Result.success("$msg (Ref: $ref)")
            } else {
                Result.failure(Exception(res.error?.message ?: "Unable to submit deletion request."))
            }
        } catch (ex: Exception) {
            Result.failure(Exception(friendlyError(ex)))
        }
    }

    suspend fun fetchNotifications(): Result<NotificationFeedDto> = runCatching {
        val res = api.getNotifications()
        if (!res.success || res.data == null) error(res.error?.message ?: "Failed to load notifications")
        res.data
    }.recoverCatching { ex ->
        error(friendlyError(ex))
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> = runCatching {
        api.markNotificationRead(notificationId)
        Unit
    }

    suspend fun markAllNotificationsRead(): Result<Unit> = runCatching {
        api.markAllNotificationsRead()
        Unit
    }

    suspend fun logout() {
        crypto.clearSessionAndBooks()
        libraryDao.clearAllBooks()
        prefs.clearUserMeta()
    }
}
