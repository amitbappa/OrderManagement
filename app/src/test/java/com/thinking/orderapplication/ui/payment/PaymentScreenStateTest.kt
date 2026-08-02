package com.thinking.orderapplication.ui.payment

import com.thinking.orderapplication.domain.model.*
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class PaymentScreenStateTest {
    @Test fun `run button is disabled without outcome`() {
        assertFalse(isRunTestPaymentEnabled(PaymentUiState(payment = payment(PaymentStatus.PENDING), isLoading = false)))
    }

    @Test fun `run button is enabled for success or failure selection`() {
        val base = PaymentUiState(payment = payment(PaymentStatus.PENDING), isLoading = false)
        assertTrue(isRunTestPaymentEnabled(base.copy(selectedScenario = SandboxPaymentScenario.SANDBOX_SUCCESS)))
        assertTrue(isRunTestPaymentEnabled(base.copy(selectedScenario = SandboxPaymentScenario.SANDBOX_FAILURE)))
    }

    @Test fun `run button is disabled during request or after terminal state`() {
        val selected = PaymentUiState(
            payment = payment(PaymentStatus.PENDING), isLoading = false,
            selectedScenario = SandboxPaymentScenario.SANDBOX_SUCCESS,
        )
        assertFalse(isRunTestPaymentEnabled(selected.copy(isProcessing = true)))
        assertFalse(isRunTestPaymentEnabled(selected.copy(payment = payment(PaymentStatus.SUCCESS))))
    }

    @Test fun `payment statuses have explicit test labels`() {
        assertEquals("Awaiting test payment", paymentStatusLabel(PaymentStatus.PENDING))
        assertEquals("Test payment successful", paymentStatusLabel(PaymentStatus.SUCCESS))
        assertEquals("Test payment failed", paymentStatusLabel(PaymentStatus.FAILED))
    }

    @Test fun `release build cannot access sandbox payment flow`() {
        assertTrue(isSandboxPaymentFlowAvailable(true))
        assertFalse(isSandboxPaymentFlowAvailable(false))
    }

    private fun payment(status: PaymentStatus) = Payment(
        10, "PAY-X", BigDecimal("500.00"), PaymentMethod.SANDBOX, "INR", status,
        30, "ORD-30", "CREATED", null, null,
    )
}
