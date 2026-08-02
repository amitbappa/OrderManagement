package com.thinking.orderapplication.domain.model

data class Review(
    val id: Long,
    val productId: Long,
    val userId: Long,
    val userName: String,
    val rating: Int,
    val comment: String?,
    val createdAt: String?,
    val updatedAt: String?,
)

data class ProductReviewSummary(
    val productId: Long,
    val averageRating: Double,
    val reviewCount: Long,
    val reviews: List<Review>,
)
