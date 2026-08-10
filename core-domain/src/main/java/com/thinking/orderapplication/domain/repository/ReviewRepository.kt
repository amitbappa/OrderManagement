package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.ProductReviewSummary
import com.thinking.orderapplication.domain.model.Review
import com.thinking.orderapplication.domain.common.ApiResult

interface ReviewRepository {
    suspend fun getProductReviews(productId: Long): ApiResult<ProductReviewSummary>
    suspend fun createReview(productId: Long, rating: Int, comment: String?): ApiResult<Review>
    suspend fun updateReview(reviewId: Long, rating: Int, comment: String?): ApiResult<Review>
    suspend fun deleteReview(reviewId: Long): ApiResult<Unit>
}
