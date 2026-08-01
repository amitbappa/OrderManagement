package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.AddToCartRequestDto
import com.thinking.orderapplication.data.remote.dto.CartResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface CartApi {
    @GET("api/cart")
    suspend fun getCart(@Query("channel") channel: String): Response<CartResponseDto>

    @POST("api/cart/items")
    suspend fun addToCart(
        @Query("channel") channel: String,
        @Body request: AddToCartRequestDto,
    ): Response<CartResponseDto>

    @PUT("api/cart/items/{cartItemId}")
    suspend fun updateQuantity(
        @Path("cartItemId") cartItemId: Long,
        @Query("quantity") quantity: Int,
        @Query("channel") channel: String,
    ): Response<CartResponseDto>

    @DELETE("api/cart/items/{cartItemId}")
    suspend fun removeItem(
        @Path("cartItemId") cartItemId: Long,
        @Query("channel") channel: String,
    ): Response<CartResponseDto>

    @DELETE("api/cart")
    suspend fun clearCart(@Query("channel") channel: String): Response<Unit>
}
