package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.PaymentResponseDto
import com.thinking.orderapplication.domain.model.*

fun PaymentResponseDto.toDomain() = Payment(
    id, paymentReference, amount, PaymentMethod.valueOf(method), currency,
    PaymentStatus.valueOf(status), orderId, orderNumber, orderStatus, createdAt, updatedAt,
)
