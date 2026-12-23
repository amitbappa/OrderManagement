package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.OrderDetailsResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderPageResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderResponseDto
import com.thinking.orderapplication.data.remote.dto.CheckoutRequestDto
import com.thinking.orderapplication.data.remote.dto.CheckoutPreviewResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderStatusHistoryResponseDto
import com.thinking.orderapplication.data.remote.dto.ShipmentResponseDto
import com.thinking.orderapplication.domain.auth.SessionGeneration
import retrofit2.http.Tag
import retrofit2.http.Body
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.POST
import retrofit2.http.Query

interface OrderApi {
    @POST("api/v2/market/basket/stores/{storeId}/preview")
    suspend fun previewMarket(
        @Path("storeId") storeId: Long,
        @Body request: CheckoutRequestDto,
        @Tag generation: SessionGeneration?,
    ): Response<CheckoutPreviewResponseDto>

    @POST("api/v2/market/basket/stores/{storeId}/checkout")
    suspend fun checkoutMarket(
        @Path("storeId") storeId: Long,
        @Body request: CheckoutRequestDto,
        @Tag generation: SessionGeneration?,
    ): Response<OrderResponseDto>

    @GET("api/v2/market/basket/stores/{storeId}/checkout")
    suspend fun marketCheckoutReceipt(
        @Path("storeId") storeId: Long,
        @Query("cartId") cartId: Long,
        @Tag generation: SessionGeneration?,
    ): Response<OrderResponseDto>

    @GET("api/orders/{id}/billing")
    suspend fun getBillingDocuments(
        @Path("id") orderId: Long,
        @Tag generation: SessionGeneration? = null,
    ):
        Response<List<com.thinking.orderapplication.data.remote.dto.BillingMetadataDto>>

    @GET("api/orders/{id}/billing/{documentId}")
    suspend fun getBillingDocument(
        @Path("id") orderId: Long,
        @Path("documentId") documentId: Long,
        @Tag generation: SessionGeneration? = null,
    ):
        Response<com.thinking.orderapplication.data.remote.dto.BillingDocumentDto>

    @retrofit2.http.Streaming
    @GET("api/orders/{id}/billing/{documentId}/pdf")
    suspend fun getBillingPdf(
        @Path("id") orderId: Long,
        @Path("documentId") documentId: Long,
        @Tag generation: SessionGeneration? = null,
    ):
        Response<okhttp3.ResponseBody>

    @POST("api/checkout/preview")
    suspend fun preview(
        @Query("channel") channel: String?,
        @Body request: CheckoutRequestDto,
        @Tag generation: SessionGeneration? = null,
    ): Response<CheckoutPreviewResponseDto>

    @POST("api/cart/checkout")
    suspend fun checkout(
        @Query("channel") channel: String?,
        @Body request: CheckoutRequestDto,
        @Tag generation: SessionGeneration? = null,
    ): Response<OrderResponseDto>

    @GET("api/orders/my")
    suspend fun getMyOrders(
        @Query("page") page: Int,
        @Query("size") size: Int,
        @Query("sort") sort: String,
        @Query("channel") channel: String?,
        @Tag generation: SessionGeneration? = null,
    ): Response<OrderPageResponseDto>

    @GET("api/orders/{id}")
    suspend fun getOrderDetails(
        @Path("id") orderId: Long,
        @Query("channel") channel: String?,
        @Tag generation: SessionGeneration? = null,
    ): Response<OrderDetailsResponseDto>

    @GET("api/orders/{id}/supply-refunds")
    suspend fun getSupplyRefunds(
        @Path("id") orderId: Long,
        @Tag generation: SessionGeneration? = null,
    ):
        Response<com.thinking.orderapplication.data.remote.dto.SupplyRefundSummaryDto>

    @GET("api/orders/{id}/history")
    suspend fun getOrderHistory(
        @Path("id") orderId: Long,
        @Query("channel") channel: String?,
        @Tag generation: SessionGeneration? = null,
    ): Response<List<OrderStatusHistoryResponseDto>>

    @GET("api/orders/{id}/tracking")
    suspend fun getTracking(
        @Path("id") orderId: Long,
        @Query("channel") channel: String?,
        @Tag generation: SessionGeneration? = null,
    ): Response<ShipmentResponseDto>

    @retrofit2.http.PUT("api/orders/{id}/cancel")
    suspend fun cancelOrder(
        @Path("id") orderId: Long,
        @Query("channel") channel: String?,
        @Tag generation: SessionGeneration? = null,
    ): Response<OrderResponseDto>
}
