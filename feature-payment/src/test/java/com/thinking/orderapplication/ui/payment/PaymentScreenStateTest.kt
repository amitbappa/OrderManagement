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

    @Test fun `payment statuses use provider-neutral labels`() {
        assertEquals("Awaiting payment", paymentStatusLabel(PaymentStatus.PENDING))
        assertEquals("Payment successful", paymentStatusLabel(PaymentStatus.SUCCESS))
        assertEquals("Payment failed", paymentStatusLabel(PaymentStatus.FAILED))
    }

    @Test fun `only a final successful payment hides manual status refresh`() {
        assertFalse(shouldShowPaymentRefresh(PaymentStatus.SUCCESS))
        assertTrue(shouldShowPaymentRefresh(PaymentStatus.PENDING))
        assertTrue(shouldShowPaymentRefresh(PaymentStatus.FAILED))
    }

    @Test fun `release build cannot access sandbox payment flow`() {
        assertTrue(isSandboxPaymentFlowAvailable(true))
        assertFalse(isSandboxPaymentFlowAvailable(false))
    }

    @Test fun `new checkout is limited to created pending or failed orders`() {
        assertTrue(shouldOfferRazorpay(payment(PaymentStatus.PENDING).copy(method = PaymentMethod.RAZORPAY)))
        assertTrue(shouldOfferRazorpay(payment(PaymentStatus.FAILED).copy(method = PaymentMethod.RAZORPAY)))
        listOf("CONFIRMED","SHIPPED","DELIVERED","CANCELLED").forEach { assertFalse(shouldOfferRazorpay(payment(PaymentStatus.PENDING).copy(method = PaymentMethod.RAZORPAY, orderStatus=it))) }
    }
    @Test fun `refund and successful states never offer a fresh Razorpay checkout`() {
        listOf(PaymentStatus.SUCCESS,PaymentStatus.REFUND_PENDING,PaymentStatus.REFUNDED,PaymentStatus.REFUND_FAILED).forEach { assertFalse(shouldOfferRazorpay(payment(it).copy(method = PaymentMethod.RAZORPAY))) }
    }

    @Test fun `sandbox and cash payments never offer Razorpay checkout`() {
        listOf(PaymentMethod.SANDBOX, PaymentMethod.CASH_ON_DELIVERY).forEach { method ->
            listOf(PaymentStatus.PENDING, PaymentStatus.FAILED).forEach { status ->
                assertFalse(shouldOfferRazorpay(payment(status).copy(method = method)))
            }
        }
        assertTrue(shouldOfferRazorpay(null))
    }

    private fun payment(status: PaymentStatus) = Payment(
        10, "PAY-X", BigDecimal("500.00"), PaymentMethod.SANDBOX, "INR", status,
        30, "ORD-30", "CREATED", null, null,
    )
}
