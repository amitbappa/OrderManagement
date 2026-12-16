package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.*
import com.thinking.orderapplication.domain.auth.SessionGeneration
import retrofit2.Response
import retrofit2.http.*

interface PaymentApi {
    @POST("api/orders/{orderId}/payments")
    suspend fun initialize(@Path("orderId") orderId: Long, @Body body: InitializePaymentRequestDto, @Tag generation: SessionGeneration? = null): Response<PaymentResponseDto>
    @POST("api/payments/{paymentId}/sandbox/process")
    suspend fun process(@Path("paymentId") paymentId: Long, @Body body: SandboxPaymentRequestDto, @Tag generation: SessionGeneration? = null): Response<PaymentResponseDto>
    @POST("api/payments/{paymentId}/synthetic-supply/process")
    suspend fun processSupply(@Path("paymentId") paymentId: Long, @Body body: SandboxPaymentRequestDto, @Tag generation: SessionGeneration? = null): Response<PaymentResponseDto>
    @POST("api/payments/{paymentId}/synthetic-supply/retry")
    suspend fun retrySupply(@Path("paymentId") paymentId: Long, @Tag generation: SessionGeneration? = null): Response<PaymentResponseDto>
    @GET("api/orders/{orderId}/payment")
    suspend fun getForOrder(@Path("orderId") orderId: Long, @Tag generation: SessionGeneration? = null): Response<PaymentResponseDto>
    @POST("api/payments/{paymentId}/retry")
    suspend fun retry(@Path("paymentId") paymentId: Long, @Tag generation: SessionGeneration? = null): Response<PaymentResponseDto>
    @POST("api/orders/{orderId}/payments/razorpay")
    suspend fun initializeRazorpay(@Path("orderId") orderId: Long, @Tag generation: SessionGeneration? = null): Response<RazorpayCheckoutResponseDto>
    @POST("api/orders/{orderId}/payments/razorpay/verify")
    suspend fun verifyRazorpay(@Path("orderId") orderId: Long, @Body body: RazorpayVerificationRequestDto, @Tag generation: SessionGeneration? = null): Response<PaymentResponseDto>
}
