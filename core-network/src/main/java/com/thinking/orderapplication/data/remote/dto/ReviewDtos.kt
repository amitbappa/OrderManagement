package com.thinking.orderapplication.data.remote.dto

data class CreateReviewRequestDto(
    val rating: Int,
    val comment: String?,
)

data class UpdateReviewRequestDto(
    val rating: Int,
    val comment: String?,
)

data class ReviewResponseDto(
    val id: Long,
    val productId: Long,
    val userId: Long,
    val userName: String,
    val rating: Int,
    val comment: String?,
    val createdAt: String?,
    val updatedAt: String?,
)

data class ProductReviewSummaryResponseDto(
    val productId: Long,
    val averageRating: Double,
    val reviewCount: Long,
    val reviews: List<ReviewResponseDto>,
)
