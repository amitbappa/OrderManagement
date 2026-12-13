package com.thinking.orderapplication.ui.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.model.Review
import com.thinking.orderapplication.domain.repository.AuthRepository
import com.thinking.orderapplication.domain.repository.ReviewRepository
import com.thinking.orderapplication.domain.common.ApiErrorKind
import com.thinking.orderapplication.domain.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReviewsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reviewRepository: ReviewRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val productId: Long =
        checkNotNull(savedStateHandle[PRODUCT_ID_KEY])
    private val _uiState = MutableStateFlow(ReviewsUiState())
    val uiState: StateFlow<ReviewsUiState> = _uiState.asStateFlow()

    init {
        loadReviews()
        loadCurrentUser()
    }

    fun loadReviews(refresh: Boolean = false) {
        val state = _uiState.value
        if (state.isRefreshing || (state.isLoading && state.summary != null)) return
        _uiState.update {
            it.copy(
                isLoading = !refresh,
                isRefreshing = refresh,
                errorMessage = if (it.isUnavailable) it.errorMessage else null,
            )
        }
        viewModelScope.launch {
            when (val result = reviewRepository.getProductReviews(productId)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        summary = result.data,
                        errorMessage = null,
                        isUnavailable = false,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = result.message,
                        isUnavailable = result.kind == ApiErrorKind.FEATURE_UNAVAILABLE,
                    )
                }
            }
        }
    }

    private fun loadCurrentUser() {
        viewModelScope.launch {
            when (val result = authRepository.getMyProfile()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(currentUserId = result.data.id)
                }
                is ApiResult.Error -> Unit
            }
        }
    }

    fun startCreate() {
        if (_uiState.value.isSubmitting || _uiState.value.isUnavailable) return
        _uiState.update {
            it.copy(
                isEditorVisible = true,
                editingReviewId = null,
                rating = 0,
                comment = "",
                ratingError = null,
                commentError = null,
                errorMessage = null,
                successMessage = null,
            )
        }
    }

    fun startEdit(review: Review) {
        val state = _uiState.value
        if (state.isSubmitting || state.isUnavailable || review.userId != state.currentUserId) return
        _uiState.update {
            it.copy(
                isEditorVisible = true,
                editingReviewId = review.id,
                rating = review.rating,
                comment = review.comment.orEmpty(),
                ratingError = null,
                commentError = null,
                errorMessage = null,
                successMessage = null,
            )
        }
    }

    fun cancelEditor() {
        if (!_uiState.value.isSubmitting) {
            _uiState.update { it.copy(isEditorVisible = false) }
        }
    }

    fun selectRating(rating: Int) {
        if (!_uiState.value.isSubmitting && rating in MIN_RATING..MAX_RATING) {
            _uiState.update { it.copy(rating = rating, ratingError = null) }
        }
    }

    fun updateComment(comment: String) {
        if (!_uiState.value.isSubmitting && comment.length <= MAX_COMMENT_LENGTH) {
            _uiState.update { it.copy(comment = comment, commentError = null) }
        }
    }

    fun submitReview() {
        val state = _uiState.value
        if (state.isSubmitting || state.isUnavailable) return
        val ratingError = if (state.rating !in MIN_RATING..MAX_RATING) {
            "Select a rating from 1 to 5."
        } else {
            null
        }
        val commentError = if (state.comment.length > MAX_COMMENT_LENGTH) {
            "Comment must not exceed 1000 characters."
        } else {
            null
        }
        if (ratingError != null || commentError != null) {
            _uiState.update {
                it.copy(ratingError = ratingError, commentError = commentError)
            }
            return
        }

        _uiState.update {
            it.copy(
                isSubmitting = true,
                errorMessage = null,
                successMessage = null,
            )
        }
        viewModelScope.launch {
            val comment = state.comment.takeIf(String::isNotBlank)
            val result = state.editingReviewId?.let { reviewId ->
                reviewRepository.updateReview(reviewId, state.rating, comment)
            } ?: reviewRepository.createReview(productId, state.rating, comment)
            when (result) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            isEditorVisible = false,
                            successMessage = if (state.editingReviewId == null) {
                                "Review submitted."
                            } else {
                                "Review updated."
                            },
                        )
                    }
                    reloadAfterMutation()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = result.message)
                }
            }
        }
    }

    fun requestDelete(review: Review) {
        val state = _uiState.value
        if (!state.isUnavailable && review.userId == state.currentUserId && state.deletingReviewId == null) {
            _uiState.update { it.copy(reviewPendingDelete = review) }
        }
    }

    fun dismissDelete() {
        if (_uiState.value.deletingReviewId == null) {
            _uiState.update { it.copy(reviewPendingDelete = null) }
        }
    }

    fun confirmDelete() {
        val review = _uiState.value.reviewPendingDelete ?: return
        if (_uiState.value.deletingReviewId != null) return
        _uiState.update {
            it.copy(
                deletingReviewId = review.id,
                errorMessage = null,
                successMessage = null,
            )
        }
        viewModelScope.launch {
            when (val result = reviewRepository.deleteReview(review.id)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            deletingReviewId = null,
                            reviewPendingDelete = null,
                            successMessage = "Review deleted.",
                        )
                    }
                    reloadAfterMutation()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        deletingReviewId = null,
                        reviewPendingDelete = null,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    private suspend fun reloadAfterMutation() {
        when (val result = reviewRepository.getProductReviews(productId)) {
            is ApiResult.Success -> _uiState.update {
                it.copy(summary = result.data, errorMessage = null, isUnavailable = false)
            }
            is ApiResult.Error -> _uiState.update {
                it.copy(errorMessage = result.message, isUnavailable = result.kind == ApiErrorKind.FEATURE_UNAVAILABLE)
            }
        }
    }

    companion object {
        const val PRODUCT_ID_KEY = "productId"
        const val MIN_RATING = 1
        const val MAX_RATING = 5
        const val MAX_COMMENT_LENGTH = 1000
    }
}
