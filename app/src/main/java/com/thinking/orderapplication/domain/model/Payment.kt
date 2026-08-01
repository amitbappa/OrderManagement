package com.thinking.orderapplication.domain.model

import java.math.BigDecimal

enum class PaymentMethod { SANDBOX }
enum class PaymentStatus { PENDING, SUCCESS, FAILED }
enum class SandboxPaymentScenario { SANDBOX_SUCCESS, SANDBOX_FAILURE, SANDBOX_PENDING }

data class Payment(
    val id: Long,
    val paymentReference: String,
    val amount: BigDecimal,
    val method: PaymentMethod,
    val currency: String,
    val status: PaymentStatus,
    val orderId: Long,
    val orderNumber: String,
    val orderStatus: String,
    val createdAt: String?,
    val updatedAt: String?,
)
