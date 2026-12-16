package com.thinking.orderapplication.ui.common

import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.PaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class PaymentFormattingTest {
    @Test fun `pending COD is due on delivery`() {
        assertEquals(
            "Payment due on delivery",
            paymentStatusLabel(PaymentMethod.CASH_ON_DELIVERY, PaymentStatus.PENDING, OrderStatus.CONFIRMED),
        )
    }

    @Test fun `collected COD is paid`() {
        assertEquals(
            "Paid",
            paymentStatusLabel(PaymentMethod.CASH_ON_DELIVERY, PaymentStatus.SUCCESS, OrderStatus.DELIVERED),
        )
    }

    @Test fun `cancelled unpaid COD is truthful`() {
        assertEquals(
            "No payment collected",
            paymentStatusLabel(PaymentMethod.CASH_ON_DELIVERY, PaymentStatus.PENDING, OrderStatus.CANCELLED),
        )
    }

    @Test fun `delivery does not imply online payment success or a refund outcome`() {
        val expected = mapOf(
            PaymentStatus.PENDING to "Payment pending",
            PaymentStatus.FAILED to "Payment failed",
            PaymentStatus.SUCCESS to "Paid",
            PaymentStatus.REFUND_PENDING to "Refund pending",
            PaymentStatus.REFUNDED to "Refunded",
            PaymentStatus.REFUND_FAILED to "Refund failed",
            null to "Unavailable",
        )
        expected.forEach { (status, label) ->
            assertEquals(label, paymentStatusLabel(PaymentMethod.RAZORPAY, status, OrderStatus.DELIVERED))
        }
        assertEquals("Unavailable", paymentMethodLabel(null))
    }
}
