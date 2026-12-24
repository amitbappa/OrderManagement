package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.AddToCartRequestDto
import com.thinking.orderapplication.data.remote.dto.CartResponseDto
import com.thinking.orderapplication.data.remote.dto.MarketBasketResponseDto
import com.thinking.orderapplication.domain.auth.SessionGeneration
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Tag

interface CartApi {
    @GET("api/v2/market/basket")
    suspend fun getMarketBasket(@Tag generation: SessionGeneration): Response<MarketBasketResponseDto>

    @POST("api/v2/market/basket/items")
    suspend fun addMarketItem(
        @Body request: AddToCartRequestDto,
        @Tag generation: SessionGeneration,
    ): Response<MarketBasketResponseDto>

    @PUT("api/v2/market/basket/items/{lineId}")
    suspend fun updateMarketItem(
        @Path("lineId") lineId: Long,
        @Query("quantity") quantity: Int,
        @Tag generation: SessionGeneration,
    ): Response<MarketBasketResponseDto>

    @DELETE("api/v2/market/basket/items/{lineId}")
    suspend fun removeMarketItem(
        @Path("lineId") lineId: Long,
        @Tag generation: SessionGeneration,
    ): Response<MarketBasketResponseDto>

    @DELETE("api/v2/market/basket")
    suspend fun clearMarketBasket(@Tag generation: SessionGeneration): Response<MarketBasketResponseDto>

    @GET("api/cart")
    suspend fun getCart(
        @Query("channel") channel: String,
        @Tag generation: SessionGeneration,
    ): Response<CartResponseDto>

    @POST("api/cart/items")
    suspend fun addToCart(
        @Query("channel") channel: String,
        @Body request: AddToCartRequestDto,
        @Tag generation: SessionGeneration,
    ): Response<CartResponseDto>

    @PUT("api/cart/items/{cartItemId}")
    suspend fun updateQuantity(
        @Path("cartItemId") cartItemId: Long,
        @Query("quantity") quantity: Int,
        @Query("channel") channel: String,
        @Tag generation: SessionGeneration,
    ): Response<CartResponseDto>

    @DELETE("api/cart/items/{cartItemId}")
    suspend fun removeItem(
        @Path("cartItemId") cartItemId: Long,
        @Query("channel") channel: String,
        @Tag generation: SessionGeneration,
    ): Response<CartResponseDto>

    @DELETE("api/cart")
    suspend fun clearCart(
        @Query("channel") channel: String,
        @Tag generation: SessionGeneration,
    ): Response<Unit>
}
