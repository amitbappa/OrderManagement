package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.common.ApiResult

interface PaymentRepository {
    suspend fun initialize(orderId: Long): ApiResult<Payment>
    suspend fun process(paymentId: Long, scenario: SandboxPaymentScenario): ApiResult<Payment>
    suspend fun getForOrder(orderId: Long): ApiResult<Payment>
    suspend fun retry(paymentId: Long): ApiResult<Payment>
}
