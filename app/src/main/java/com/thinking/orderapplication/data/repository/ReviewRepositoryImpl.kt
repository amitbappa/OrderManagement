package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.ReviewApi
import com.thinking.orderapplication.data.remote.dto.CreateReviewRequestDto
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.dto.UpdateReviewRequestDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.ProductReviewSummary
import com.thinking.orderapplication.domain.model.Review
import com.thinking.orderapplication.domain.repository.ReviewRepository
import com.thinking.orderapplication.domain.common.ApiResult
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

class ReviewRepositoryImpl @Inject constructor(
    private val reviewApi: ReviewApi,
    private val gson: Gson,
) : ReviewRepository {
    override suspend fun getProductReviews(
        productId: Long,
    ): ApiResult<ProductReviewSummary> = execute(
        request = { reviewApi.getProductReviews(productId) },
        transform = { it.toDomain() },
    )

    override suspend fun createReview(
        productId: Long,
        rating: Int,
        comment: String?,
    ): ApiResult<Review> = execute(
        request = {
            reviewApi.createReview(productId, CreateReviewRequestDto(rating, comment))
        },
        transform = { it.toDomain() },
    )

    override suspend fun updateReview(
        reviewId: Long,
        rating: Int,
        comment: String?,
    ): ApiResult<Review> = execute(
        request = {
            reviewApi.updateReview(reviewId, UpdateReviewRequestDto(rating, comment))
        },
        transform = { it.toDomain() },
    )

    override suspend fun deleteReview(reviewId: Long): ApiResult<Unit> {
        return try {
            val response = reviewApi.deleteReview(reviewId)
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                errorResult(response)
            }
        } catch (_: IOException) {
            networkError()
        } catch (_: Exception) {
            ApiResult.Error("Something went wrong. Please try again.")
        }
    }

    private suspend fun <Dto : Any, Domain> execute(
        request: suspend () -> Response<Dto>,
        transform: (Dto) -> Domain,
    ): ApiResult<Domain> {
        return try {
            val response = request()
            val body = response.body()
            when {
                response.isSuccessful && body != null -> ApiResult.Success(transform(body))
                response.isSuccessful -> ApiResult.Error(
                    "The server returned an empty response.",
                    response.code(),
                )
                else -> errorResult(response)
            }
        } catch (_: IOException) {
            networkError()
        } catch (_: Exception) {
            ApiResult.Error("Something went wrong. Please try again.")
        }
    }

    private fun errorResult(response: Response<*>): ApiResult.Error {
        val backendMessage = response.errorBody()
            ?.string()
            ?.takeIf(String::isNotBlank)
            ?.let {
                runCatching {
                    gson.fromJson(it, ErrorResponseDto::class.java).message
                }.getOrNull()
            }
            ?.takeIf(String::isNotBlank)
        return ApiResult.Error(
            backendMessage ?: defaultMessage(response.code()),
            response.code(),
        )
    }

    private fun defaultMessage(status: Int): String = when (status) {
        400 -> "This review is not allowed or contains invalid information."
        401 -> "Your session has expired. Please log in again."
        403 -> "You do not have permission to change this review."
        404 -> "The product or review was not found."
        409 -> "You have already reviewed this product."
        else -> "The review request could not be completed."
    }

    private fun networkError() = ApiResult.Error(
        "Unable to reach the server. Check your connection and try again.",
    )
}
