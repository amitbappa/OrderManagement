package com.thinking.orderapplication.ui.common

import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.Payment
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.PaymentStatus

fun paymentMethodLabel(method: PaymentMethod?): String = when (method) {
    PaymentMethod.CASH_ON_DELIVERY -> "Cash on Delivery"
    PaymentMethod.RAZORPAY -> "Pay Online (Razorpay)"
    PaymentMethod.SANDBOX -> "Online test payment"
    null -> "Unavailable"
}

fun paymentStatusLabel(
    method: PaymentMethod?,
    status: PaymentStatus?,
    orderStatus: OrderStatus,
): String = when {
    method == PaymentMethod.CASH_ON_DELIVERY && status == PaymentStatus.SUCCESS -> "Paid"
    method == PaymentMethod.CASH_ON_DELIVERY && orderStatus == OrderStatus.CANCELLED -> "No payment collected"
    method == PaymentMethod.CASH_ON_DELIVERY && status == PaymentStatus.PENDING -> "Payment due on delivery"
    status == PaymentStatus.SUCCESS -> "Paid"
    status == PaymentStatus.PENDING -> "Payment pending"
    status == PaymentStatus.FAILED -> "Payment failed"
    status == PaymentStatus.REFUND_PENDING -> "Refund pending"
    status == PaymentStatus.REFUNDED -> "Refunded"
    status == PaymentStatus.REFUND_FAILED -> "Refund failed"
    else -> "Unavailable"
}

fun paymentStatusLabel(payment: Payment, orderStatus: OrderStatus): String =
    paymentStatusLabel(payment.method, payment.status, orderStatus)
