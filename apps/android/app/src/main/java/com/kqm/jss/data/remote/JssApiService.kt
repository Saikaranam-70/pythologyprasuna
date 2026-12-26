package com.kqm.jss.data.remote

import com.kqm.jss.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

interface JssApiService {
    @POST("auth/otp/request")
    suspend fun requestOtp(@Body body: OtpRequestDto): ApiEnvelope<Map<String, Boolean>>

    @POST("auth/otp/verify")
    suspend fun verifyOtp(@Body body: OtpVerifyDto): ApiEnvelope<AuthTokenBundleDto>

    @POST("devices/register")
    suspend fun registerDevice(@Body body: RegisterDeviceDto): Response<ApiEnvelope<RegisterDeviceResultDto>>

    @POST("devices/replacement-requests")
    suspend fun submitReplacement(@Body body: ReplacementRequestSubmitDto): ApiEnvelope<ReplacementRequestItemDto>

    @GET("devices/replacement-requests")
    suspend fun getReplacementRequests(): ApiEnvelope<List<ReplacementRequestItemDto>>

    @GET("books")
    suspend fun getBooks(
        @Query("q") q: String? = null,
        @Query("category") category: String? = null,
        @Query("featured") featured: Boolean? = null,
        @Query("bestseller") bestseller: Boolean? = null,
        @Query("newRelease") newRelease: Boolean? = null
    ): ApiEnvelope<PagedBooksDto>

    @GET("books/{slug}")
    suspend fun getBookBySlug(@Path("slug") slug: String): ApiEnvelope<BookDto>

    @GET("categories")
    suspend fun getCategories(): ApiEnvelope<List<BookCategoryDto>>

    @GET("library")
    suspend fun getMyLibrary(): ApiEnvelope<List<LibraryItemDto>>

    @POST("library/{bookId}/access-token")
    suspend fun requestContentAccess(@Path("bookId") bookId: String): ApiEnvelope<ContentAccessTokenDto>

    @PUT("reading/{bookId}/progress")
    suspend fun syncProgress(@Path("bookId") bookId: String, @Body body: SyncProgressDto): ApiEnvelope<Any>

    @GET("users/me")
    suspend fun getProfile(): ApiEnvelope<UserProfileDto>

    @PATCH("users/me")
    suspend fun updateProfile(@Body body: UpdateProfileRequestDto): ApiEnvelope<UserProfileDto>

    @POST("users/me/delete-request")
    suspend fun requestAccountDeletion(@Body body: Map<String, String>): ApiEnvelope<Map<String, Any>>

    @GET("users/me/wishlist")
    suspend fun getWishlist(): ApiEnvelope<List<Map<String, Any>>>

    @POST("users/me/wishlist/{bookId}")
    suspend fun addWishlist(@Path("bookId") bookId: String): ApiEnvelope<Map<String, Boolean>>

    @DELETE("users/me/wishlist/{bookId}")
    suspend fun removeWishlist(@Path("bookId") bookId: String): ApiEnvelope<Map<String, Boolean>>

    @POST("orders/mobile-demo-purchase")
    suspend fun purchaseBookInApp(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: Map<String, String>
    ): ApiEnvelope<MobilePurchaseResultDto>

    @POST("orders/quote")
    suspend fun calculateOrderQuote(@Body body: QuoteRequestDto): ApiEnvelope<OrderQuoteDto>

    @POST("orders")
    suspend fun createOrder(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: CreateOrderRequestDto
    ): ApiEnvelope<CreateOrderResultDto>

    @POST("payments/test-gateway/complete")
    suspend fun completeTestGatewayPayment(
        @Body body: CompleteTestPaymentRequestDto
    ): ApiEnvelope<TestGatewayOutcomeDto>

    @POST("payments/google-play/verify")
    suspend fun verifyGooglePlayPurchase(
        @Body body: GooglePlayVerifyRequestDto
    ): ApiEnvelope<GooglePlayVerifyResultDto>

    @GET("reviews/book/{bookId}")
    suspend fun getBookReviews(@Path("bookId") bookId: String): ApiEnvelope<List<ReviewDto>>

    @POST("reviews")
    suspend fun submitReview(@Body body: SubmitReviewRequestDto): ApiEnvelope<ReviewDto>

    @GET("notifications")
    suspend fun getNotifications(): ApiEnvelope<NotificationFeedDto>

    @POST("notifications/{notificationId}/read")
    suspend fun markNotificationRead(@Path("notificationId") notificationId: String): ApiEnvelope<Map<String, Boolean>>

    @POST("notifications/read-all")
    suspend fun markAllNotificationsRead(): ApiEnvelope<Map<String, Boolean>>

    @POST("devices/push-token")
    suspend fun updatePushToken(@Body body: Map<String, String>): ApiEnvelope<Map<String, Boolean>>
}
