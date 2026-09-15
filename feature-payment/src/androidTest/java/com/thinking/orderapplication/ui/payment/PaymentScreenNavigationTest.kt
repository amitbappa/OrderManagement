package com.thinking.orderapplication.ui.payment

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import com.thinking.orderapplication.domain.model.Payment
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.PaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class PaymentScreenNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun successfulPaymentTracksOrderAndDoesNotOfferRefresh() {
        var trackedOrder: Long? = null
        show(PaymentStatus.SUCCESS, onOrderDetails = { trackedOrder = it })

        composeRule.onNodeWithText("Payment successful").assertIsDisplayed()
        composeRule.onNodeWithText("Refresh status").assertDoesNotExist()
        composeRule.onNodeWithText("Track order").performClick()

        assertEquals(30L, trackedOrder)
    }

    @Test
    fun successfulPaymentTopBackUsesOrdersCallback() {
        var backCount = 0
        show(PaymentStatus.SUCCESS, onBack = { backCount++ })

        composeRule.onNodeWithText("Back").performClick()

        assertEquals(1, backCount)
    }

    @Test
    fun successfulPaymentSystemBackUsesOrdersCallback() {
        var backCount = 0
        show(PaymentStatus.SUCCESS, onBack = { backCount++ })

        pressBack()
        composeRule.waitForIdle()

        assertEquals(1, backCount)
    }

    @Test
    fun pendingPaymentRetainsRefreshAndExistingDetailsAction() {
        show(PaymentStatus.PENDING)

        composeRule.onNodeWithText("Refresh status").assertIsDisplayed()
        composeRule.onNodeWithText("View order details").assertIsDisplayed()
        composeRule.onNodeWithText("Track order").assertDoesNotExist()
        composeRule.onNodeWithText("Back to orders").assertDoesNotExist()
    }

    @Test
    fun failedPaymentRetainsRetryRefreshAndDetailsActions() {
        show(PaymentStatus.FAILED)

        composeRule.onNodeWithText("Retry this payment").assertIsDisplayed()
        composeRule.onNodeWithText("Refresh status").assertIsDisplayed()
        composeRule.onNodeWithText("View order details").assertIsDisplayed()
    }

    private fun show(
        status: PaymentStatus,
        onBack: () -> Unit = {},
        onOrderDetails: (Long) -> Unit = {},
    ) {
        composeRule.setContent {
            MaterialTheme {
                PaymentScreen(
                    state = PaymentUiState(isLoading = false, payment = payment(status)),
                    onBack = onBack,
                    onOrderDetails = onOrderDetails,
                    onSelect = {},
                    onProcess = {},
                    onRefresh = {},
                    onRetry = {},
                    onRazorpay = {},
                    razorpayAvailable = true,
                    sandboxPaymentAllowed = false,
                )
            }
        }
    }

    private fun payment(status: PaymentStatus) = Payment(
        id = 10,
        paymentReference = "PAY-DEMO",
        amount = BigDecimal("500.00"),
        method = PaymentMethod.RAZORPAY,
        currency = "INR",
        status = status,
        orderId = 30,
        orderNumber = "ORD-30",
        orderStatus = "CONFIRMED",
        createdAt = null,
        updatedAt = null,
    )
}
