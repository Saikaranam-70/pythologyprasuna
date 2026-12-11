package com.kqm.jss.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kqm.jss.data.remote.dto.BookCategoryDto
import com.kqm.jss.data.remote.dto.BookDto
import com.kqm.jss.data.remote.dto.CreateOrderResultDto
import com.kqm.jss.data.remote.dto.OrderQuoteDto
import com.kqm.jss.data.remote.dto.ReviewDto
import com.kqm.jss.data.remote.dto.TestGatewayOutcomeDto
import com.kqm.jss.domain.repository.JssRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CatalogUiState(
    val isLoading: Boolean = false,
    val isPurchasing: Boolean = false,
    val purchaseError: String? = null,
    val activeQuote: OrderQuoteDto? = null,
    val pendingOrder: CreateOrderResultDto? = null,
    val gatewayOutcome: TestGatewayOutcomeDto? = null,
    val couponMessage: String? = null,
    val featuredBooks: List<BookDto> = emptyList(),
    val newReleases: List<BookDto> = emptyList(),
    val bestsellers: List<BookDto> = emptyList(),
    val allBooks: List<BookDto> = emptyList(),
    val searchResults: List<BookDto> = emptyList(),
    val categories: List<BookCategoryDto> = emptyList(),
    val wishlistBookIds: Set<String> = emptySet(),
    val selectedBook: BookDto? = null,
    val bookReviews: List<ReviewDto> = emptyList(),
    val isLoadingReviews: Boolean = false,
    val isSubmittingReview: Boolean = false,
    val reviewSubmitMessage: String? = null,
    val reviewSubmitError: String? = null
)

@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val repository: JssRepository
) : ViewModel() {
    private val _state = MutableStateFlow(CatalogUiState())
    val state: StateFlow<CatalogUiState> = _state.asStateFlow()

    init {
        refreshCatalog()
    }

    fun refreshCatalog() {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            coroutineScope {
                val featuredDef = async { repository.fetchCatalog(featured = true) }
                val newRelDef = async { repository.fetchCatalog(newRelease = true) }
                val bestDef = async { repository.fetchCatalog(bestseller = true) }
                val allDef = async { repository.fetchCatalog() }
                val catsDef = async { repository.fetchCategories() }
                val wishDef = async { repository.fetchWishlistIds() }
                val featured = featuredDef.await()
                val newRel = newRelDef.await()
                val best = bestDef.await()
                val all = allDef.await()
                val cats = catsDef.await()
                val wish = wishDef.await()
                _state.update {
                    it.copy(
                        isLoading = false,
                        featuredBooks = featured,
                        newReleases = newRel,
                        bestsellers = best,
                        allBooks = all,
                        searchResults = all,
                        categories = cats,
                        wishlistBookIds = wish
                    )
                }
            }
        }
    }

    fun search(query: String, categorySlug: String? = null) {
        viewModelScope.launch {
            val results = repository.fetchCatalog(
                q = query.takeIf { it.isNotBlank() },
                category = categorySlug
            )
            _state.update { it.copy(searchResults = results) }
        }
    }

    fun selectBookBySlug(slug: String) {
        val local = _state.value.allBooks.find { it.slug == slug }
        _state.update {
            it.copy(
                selectedBook = local,
                purchaseError = null,
                activeQuote = null,
                pendingOrder = null,
                gatewayOutcome = null,
                couponMessage = null,
                bookReviews = emptyList(),
                reviewSubmitMessage = null,
                reviewSubmitError = null
            )
        }
        if (local != null) {
            loadReviews(local.id)
        }
    }

    fun loadReviews(bookId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingReviews = true) }
            val items = repository.fetchBookReviews(bookId)
            _state.update { it.copy(isLoadingReviews = false, bookReviews = items) }
        }
    }

    fun submitBookReview(bookId: String, rating: Int, title: String, body: String) {
        if (rating !in 1..5) {
            _state.update { it.copy(reviewSubmitError = "Please select a star rating from 1 to 5.") }
            return
        }
        if (title.trim().length < 2 || body.trim().length < 4) {
            _state.update { it.copy(reviewSubmitError = "Please add a short headline and review comment.") }
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isSubmittingReview = true,
                    reviewSubmitError = null,
                    reviewSubmitMessage = null
                )
            }
            repository.submitBookReview(bookId, rating, title, body)
                .onSuccess {
                    val refreshed = repository.fetchBookReviews(bookId)
                    val newCount = refreshed.size
                    val newAvg = if (newCount > 0) {
                        Math.round((refreshed.sumOf { r -> r.rating }.toDouble() / newCount) * 10.0) / 10.0
                    } else 0.0
                    _state.update { s ->
                        s.copy(
                            isSubmittingReview = false,
                            bookReviews = refreshed,
                            selectedBook = s.selectedBook?.takeIf { b -> b.id == bookId }?.copy(
                                ratingAvg = newAvg,
                                reviewCount = newCount
                            ) ?: s.selectedBook,
                            reviewSubmitMessage = "Thank you! Your rating and review are now live."
                        )
                    }
                    refreshCatalog()
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isSubmittingReview = false,
                            reviewSubmitError = err.message ?: "Unable to submit review right now."
                        )
                    }
                }
        }
    }

    fun applyCoupon(bookId: String, couponCode: String) {
        viewModelScope.launch {
            _state.update { it.copy(couponMessage = null, purchaseError = null) }
            repository.calculateOrderQuote(bookId, couponCode.trim())
                .onSuccess { quote ->
                    _state.update {
                        it.copy(
                            activeQuote = quote,
                            couponMessage = if (quote.discountTotalMinor > 0) {
                                "Coupon applied: -₹${quote.discountTotalMinor / 100}"
                            } else {
                                "Price updated."
                            }
                        )
                    }
                }
                .onFailure { err ->
                    _state.update { it.copy(couponMessage = err.message ?: "Invalid coupon") }
                }
        }
    }

    fun initiateGatewayOrder(bookId: String, couponCode: String?) {
        viewModelScope.launch {
            _state.update { it.copy(isPurchasing = true, purchaseError = null, gatewayOutcome = null) }
            repository.createPendingOrder(bookId, couponCode)
                .onSuccess { order ->
                    _state.update { it.copy(isPurchasing = false, pendingOrder = order) }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isPurchasing = false,
                            purchaseError = err.message ?: "Unable to initialize payment order."
                        )
                    }
                }
        }
    }

    fun completeTestGateway(orderId: String, paymentMethod: String, outcome: String, onUnlocked: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isPurchasing = true, purchaseError = null) }
            repository.completeTestGatewayPayment(orderId, paymentMethod, outcome)
                .onSuccess { res ->
                    _state.update {
                        it.copy(
                            isPurchasing = false,
                            pendingOrder = if (res.unlocked) null else it.pendingOrder,
                            gatewayOutcome = res,
                            purchaseError = if (!res.unlocked) res.message else null
                        )
                    }
                    if (res.unlocked) {
                        onUnlocked()
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isPurchasing = false,
                            purchaseError = err.message ?: "Payment failed."
                        )
                    }
                }
        }
    }

    fun resetGatewaySession() {
        _state.update {
            it.copy(pendingOrder = null, gatewayOutcome = null, purchaseError = null)
        }
    }

    fun toggleWishlist(bookId: String) {
        val addToWishlist = bookId !in _state.value.wishlistBookIds
        _state.update { s ->
            val next = if (addToWishlist) s.wishlistBookIds + bookId else s.wishlistBookIds - bookId
            s.copy(wishlistBookIds = next)
        }
        viewModelScope.launch {
            repository.setBookWishlisted(bookId, addToWishlist)
        }
    }
}
