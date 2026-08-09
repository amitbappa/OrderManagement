package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.WishlistResponseDto
import com.thinking.orderapplication.data.remote.dto.AddWishlistProductRequestDto
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Body
import retrofit2.http.Path
import retrofit2.http.Query

interface WishlistApi {
    @GET("api/wishlist")
    suspend fun getWishlist(@Query("channel") channel: String): Response<WishlistResponseDto>

    @POST("api/wishlist/products/{productId}")
    suspend fun addProduct(
        @Path("productId") productId: Long,
        @Query("channel") channel: String,
        @Body request: AddWishlistProductRequestDto,
    ): Response<WishlistResponseDto>

    @DELETE("api/wishlist/products/{productId}")
    suspend fun removeProduct(
        @Path("productId") productId: Long,
    ): Response<WishlistResponseDto>
}
