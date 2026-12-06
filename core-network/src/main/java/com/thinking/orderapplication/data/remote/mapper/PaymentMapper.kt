package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.*
import com.thinking.orderapplication.domain.model.*

fun PaymentResponseDto.toDomain() = Payment(
    id, paymentReference, amount, PaymentMethod.valueOf(method), currency,
    PaymentStatus.valueOf(status), orderId, orderNumber, orderStatus, createdAt, updatedAt, refundAmount,
)
fun RazorpayCheckoutResponseDto.toDomain() = com.thinking.orderapplication.domain.model.RazorpayCheckout(paymentId, paymentReference, razorpayKeyId, razorpayOrderId, amountMinor, amount, currency)
