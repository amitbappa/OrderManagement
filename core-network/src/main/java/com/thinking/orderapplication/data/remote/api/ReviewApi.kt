package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.CreateReviewRequestDto
import com.thinking.orderapplication.data.remote.dto.ProductReviewSummaryResponseDto
import com.thinking.orderapplication.data.remote.dto.ReviewResponseDto
import com.thinking.orderapplication.data.remote.dto.UpdateReviewRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ReviewApi {
    @GET("api/products/{productId}/reviews")
    suspend fun getProductReviews(
        @Path("productId") productId: Long,
    ): Response<ProductReviewSummaryResponseDto>

    @POST("api/products/{productId}/reviews")
    suspend fun createReview(
        @Path("productId") productId: Long,
        @Body request: CreateReviewRequestDto,
    ): Response<ReviewResponseDto>

    @PUT("api/reviews/{reviewId}")
    suspend fun updateReview(
        @Path("reviewId") reviewId: Long,
        @Body request: UpdateReviewRequestDto,
    ): Response<ReviewResponseDto>

    @DELETE("api/reviews/{reviewId}")
    suspend fun deleteReview(
        @Path("reviewId") reviewId: Long,
    ): Response<Unit>
}
