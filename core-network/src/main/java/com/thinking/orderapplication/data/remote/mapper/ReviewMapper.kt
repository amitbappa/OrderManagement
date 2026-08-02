package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.ProductReviewSummaryResponseDto
import com.thinking.orderapplication.data.remote.dto.ReviewResponseDto
import com.thinking.orderapplication.domain.model.ProductReviewSummary
import com.thinking.orderapplication.domain.model.Review

fun ReviewResponseDto.toDomain(): Review = Review(
    id = id,
    productId = productId,
    userId = userId,
    userName = userName,
    rating = rating,
    comment = comment,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ProductReviewSummaryResponseDto.toDomain(): ProductReviewSummary =
    ProductReviewSummary(
        productId = productId,
        averageRating = averageRating,
        reviewCount = reviewCount,
        reviews = reviews.map(ReviewResponseDto::toDomain),
    )
