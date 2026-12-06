package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class InitializePaymentRequestDto(val method: String = "SANDBOX")
data class SandboxPaymentRequestDto(val scenario: String)
data class RazorpayVerificationRequestDto(val razorpayPaymentId: String, val razorpayOrderId: String, val razorpaySignature: String)
data class RazorpayCheckoutResponseDto(val paymentId: Long, val paymentReference: String, val razorpayKeyId: String, val razorpayOrderId: String, val amountMinor: Long, val amount: BigDecimal, val currency: String)
data class PaymentResponseDto(
    val id: Long,
    val paymentReference: String,
    val amount: BigDecimal,
    val method: String,
    val currency: String,
    val status: String,
    val orderId: Long,
    val orderNumber: String,
    val orderStatus: String,
    val createdAt: String?,
    val updatedAt: String?,
    val refundAmount: BigDecimal? = null,
)
