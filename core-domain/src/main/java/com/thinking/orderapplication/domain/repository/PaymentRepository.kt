package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.common.ApiResult

interface PaymentRepository {
    suspend fun initialize(orderId: Long): ApiResult<Payment>
    suspend fun process(paymentId: Long, scenario: SandboxPaymentScenario): ApiResult<Payment>
    suspend fun getForOrder(orderId: Long): ApiResult<Payment>
    suspend fun retry(paymentId: Long): ApiResult<Payment>
    suspend fun processSyntheticSupply(paymentId: Long, scenario: SandboxPaymentScenario): ApiResult<Payment> =
        ApiResult.Error("The synthetic supply payment is unavailable.")
    suspend fun retrySyntheticSupply(paymentId: Long): ApiResult<Payment> =
        ApiResult.Error("The synthetic supply payment is unavailable.")
    suspend fun initializeRazorpay(orderId: Long): ApiResult<RazorpayCheckout>
    suspend fun verifyRazorpay(orderId: Long, paymentId: String, providerOrderId: String, signature: String): ApiResult<Payment>
}
