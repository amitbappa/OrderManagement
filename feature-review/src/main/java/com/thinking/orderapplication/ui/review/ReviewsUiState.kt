package com.thinking.orderapplication.ui.review

import com.thinking.orderapplication.domain.model.ProductReviewSummary
import com.thinking.orderapplication.domain.model.Review

data class ReviewsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val summary: ProductReviewSummary? = null,
    val currentUserId: Long? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isEditorVisible: Boolean = false,
    val editingReviewId: Long? = null,
    val rating: Int = 0,
    val comment: String = "",
    val ratingError: String? = null,
    val commentError: String? = null,
    val isSubmitting: Boolean = false,
    val reviewPendingDelete: Review? = null,
    val deletingReviewId: Long? = null,
    val isUnavailable: Boolean = false,
)
