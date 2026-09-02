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
}
