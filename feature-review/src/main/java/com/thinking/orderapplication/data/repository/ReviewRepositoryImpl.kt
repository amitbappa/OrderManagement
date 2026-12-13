package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.ApiErrorParser
import com.thinking.orderapplication.data.remote.api.ReviewApi
import com.thinking.orderapplication.data.remote.dto.CreateReviewRequestDto
import com.thinking.orderapplication.data.remote.dto.UpdateReviewRequestDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.ProductReviewSummary
import com.thinking.orderapplication.domain.model.Review
import com.thinking.orderapplication.domain.repository.ReviewRepository
import com.thinking.orderapplication.domain.common.ApiErrorKind
import com.thinking.orderapplication.domain.common.ApiResult
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

class ReviewRepositoryImpl @Inject constructor(
    private val reviewApi: ReviewApi,
    gson: Gson,
) : ReviewRepository {
    private val errors = ApiErrorParser(gson)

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
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            networkError()
        } catch (_: Exception) {
            unexpectedError()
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
                    kind = ApiErrorKind.UNEXPECTED,
                )
                else -> errorResult(response)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            networkError()
        } catch (_: Exception) {
            unexpectedError()
        }
    }

    private fun errorResult(response: Response<*>): ApiResult.Error =
        errors.featureError(response, "Reviews are unavailable on this connection.", ::defaultMessage)

    private fun defaultMessage(status: Int): String = when (status) {
        400 -> "This review is not allowed or contains invalid information."
        403 -> "You do not have permission to access or change reviews."
        409 -> "You have already reviewed this product."
        in 500..599 -> "The server could not complete the review request. Try again."
        else -> "The review request could not be completed."
    }

    private fun networkError() = ApiResult.Error(
        "Unable to reach the server. Check your connection and try again.",
        kind = ApiErrorKind.NETWORK,
    )

    private fun unexpectedError() =
        ApiResult.Error("Something went wrong. Please try again.", kind = ApiErrorKind.UNEXPECTED)
}
