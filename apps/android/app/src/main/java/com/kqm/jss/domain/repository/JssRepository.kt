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
import kotlinx.coroutines.flow.first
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

    // A replacement request can use the OTP token only during this login attempt.
    private var replacementToken: String? = null

    suspend fun requestOtp(email: String): Result<Unit> = runCatching {
        replacementToken = null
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
            if (!authRes.data.email.equals(prefs.userEmail.first(), ignoreCase = true)) {
                logout()
            }
            val installSecret = crypto.getOrCreateInstallationSecret()
            val report = integrityChecker.evaluateDeviceIntegrity()
            val regResponse = api.registerDevice(
                "Bearer ${authRes.data.accessToken}",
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
                // The replacement request needs an account token before a device can be bound.
                replacementToken = authRes.data.accessToken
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
                val deviceId = data.deviceId
                if (deviceId.isNullOrBlank() || data.deviceAccessToken.isNullOrBlank() ||
                    data.deviceRefreshToken.isNullOrBlank()) {
                    error("Device registration incomplete. Please sign in again.")
                }
                crypto.saveTokens(data.deviceAccessToken, data.deviceRefreshToken)
                prefs.saveSessionMeta(authRes.data.email, deviceId)
                AuthOutcome.Authenticated(deviceId, authRes.data.profileCompleted)
            } else {
                val errMsg = body?.error?.message ?: parseErrorMessage(regResponse.errorBody()?.string())
                AuthOutcome.Error(errMsg ?: "Device registration failed (${regResponse.code()})")
            }
        } catch (ex: Exception) {
            AuthOutcome.Error(friendlyError(ex))
        }
    }

    private fun parseErrorMessage(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val jsonMsg = runCatching {
            org.json.JSONObject(raw).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        }.getOrNull()
        if (!jsonMsg.isNullOrBlank()) return jsonMsg
        return runCatching {
            val type = object : TypeToken<ApiEnvelope<Any>>() {}.type
            Gson().fromJson<ApiEnvelope<Any>>(raw, type)?.error?.message
        }.getOrNull()
    }

    private fun friendlyError(ex: Throwable): String {
        if (ex is HttpException) {
            val raw = runCatching { ex.response()?.errorBody()?.string() }.getOrNull()
            val parsed = parseErrorMessage(raw)
            if (!parsed.isNullOrBlank()) return parsed
            if (ex.code() == 401) {
                return "Session expired. Please sign out (Profile -> Settings) and sign in again with your registered email."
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
        val token = replacementToken ?: crypto.getAccessToken() ?: error("Please sign in again.")
        val res = api.submitReplacement(
            "Bearer $token",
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

    suspend fun reviewAction(id: String, block: Boolean) = runCatching {
        val result = if (block) api.blockReviewer(id) else api.reportReview(id)
        check(result.success)
    }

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

    suspend fun refreshLibrary(): List<LibraryBookEntity> {
        val session = prefs.activeDeviceId.first() ?: return emptyList()
        val remote = runCatching { api.getMyLibrary().data }.getOrNull() ?: return emptyList()
        if (session != prefs.activeDeviceId.first()) return emptyList()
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
                    lastReadEpochMs = item.lastReadAt?.let { runCatching { java.time.Instant.parse(it).toEpochMilli() }.getOrNull() } ?: 0L
                )
            }
            libraryDao.replaceLibrary(entities)
            return entities
        }
        libraryDao.clearAllBooks()
        return emptyList()
    }

    suspend fun fetchProtectedBookBytes(bookId: String): Result<Pair<String, ByteArray>> = withContext(Dispatchers.IO) {
        runCatching {
            val cached = crypto.readEncryptedBook(bookId)
            val access = try {
                api.requestContentAccess(bookId)
            } catch (ex: HttpException) {
                error(friendlyError(ex))
            }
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
        replacementToken = null
        crypto.clearSessionAndBooks()
        libraryDao.clearSession()
        prefs.clearUserMeta()
    }
}
