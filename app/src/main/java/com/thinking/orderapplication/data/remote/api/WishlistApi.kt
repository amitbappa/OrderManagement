package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.WishlistResponseDto
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface WishlistApi {
    @GET("api/wishlist")
    suspend fun getWishlist(): Response<WishlistResponseDto>

    @POST("api/wishlist/products/{productId}")
    suspend fun addProduct(
        @Path("productId") productId: Long,
    ): Response<WishlistResponseDto>

    @DELETE("api/wishlist/products/{productId}")
    suspend fun removeProduct(
        @Path("productId") productId: Long,
    ): Response<WishlistResponseDto>
}
