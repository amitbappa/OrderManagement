package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.OrderDetailsResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderPageResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderResponseDto
import com.thinking.orderapplication.data.remote.dto.CheckoutRequestDto
import retrofit2.http.Body
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.POST
import retrofit2.http.Query

interface OrderApi {
    @POST("api/cart/checkout")
    suspend fun checkout(@Body request: CheckoutRequestDto): Response<OrderResponseDto>

    @GET("api/orders/my")
    suspend fun getMyOrders(
        @Query("page") page: Int,
        @Query("size") size: Int,
        @Query("sort") sort: String,
    ): Response<OrderPageResponseDto>

    @GET("api/orders/{id}")
    suspend fun getOrderDetails(
        @Path("id") orderId: Long,
    ): Response<OrderDetailsResponseDto>
}
