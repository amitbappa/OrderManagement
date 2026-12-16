package com.thinking.orderapplication.ui.order.history

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.OrderSummary
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.PaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class OrderHistoryScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun clickingOrderInvokesDetailsCallbackWithBackendId() {
        var openedId: Long? = null
        composeRule.setContent {
            MaterialTheme {
                OrderHistoryScreen(
                    state = OrderHistoryUiState(
                        orders = listOf(OrderSummary(
                            id = 7,
                            orderNumber = "ORD-7",
                            status = "CONFIRMED",
                            totalAmount = BigDecimal.TEN,
                            createdAt = "2026-09-14T11:47:40",
                            mappedStatus = OrderStatus.CONFIRMED,
                            storeName = "Demo Restaurant",
                        )),
                        isLoading = false,
                        showFilters = true,
                    ),
                    onBack = {},
                    onOrderClick = { openedId = it.id },
                    onContinueShopping = {},
                    onRetry = {},
                    onRefresh = {},
                    onLoadMore = {},
                    customerRootStyle = true,
                )
            }
        }

        composeRule.onNodeWithText("ORD-7").performClick()
        composeRule.onNodeWithText("Demo Restaurant").assertExists()
        composeRule.onNodeWithText("Confirmed").assertExists()
        val card = composeRule.onNodeWithText("ORD-7").fetchSemanticsNode()
        assertEquals("Open ORD-7", card.config[SemanticsActions.OnClick].label)
        composeRule.onNodeWithText("All").assertIsSelected()
        composeRule.onNodeWithText("Food").assertExists()
        composeRule.onNodeWithText("Market").assertExists()
        assertEquals(7L, openedId)
    }

    @Test
    fun historyDisclosesPaymentFromTheSummaryAndKeepsMissingDataOptional() {
        val order = OrderSummary(
            id = 7,
            orderNumber = "FOOD-7",
            status = "DELIVERED",
            totalAmount = BigDecimal.TEN,
            createdAt = null,
            mappedStatus = OrderStatus.DELIVERED,
            orderChannel = OrderChannel.FOOD,
            paymentMethod = PaymentMethod.CASH_ON_DELIVERY,
            paymentStatus = PaymentStatus.PENDING,
        )
        composeRule.setContent {
            MaterialTheme {
                OrderHistoryScreen(
                    state = OrderHistoryUiState(
                        orders = listOf(
                            order,
                            order.copy(
                                id = 8,
                                orderNumber = "MARKET-8",
                                orderChannel = OrderChannel.MARKET,
                                paymentMethod = PaymentMethod.SANDBOX,
                                paymentStatus = PaymentStatus.FAILED,
                            ),
                            order.copy(id = 9, orderNumber = "FOOD-9", paymentMethod = null, paymentStatus = null),
                        ),
                        isLoading = false,
                        showFilters = true,
                    ),
                    onBack = {},
                    onOrderClick = {},
                    onContinueShopping = {},
                    onRetry = {},
                    onRefresh = {},
                    onLoadMore = {},
                    customerRootStyle = true,
                )
            }
        }
        composeRule.onNodeWithText("Payment: Cash on Delivery").assertExists()
        composeRule.onNodeWithText("Payment due on delivery").assertExists()
        composeRule.onNodeWithText("Payment: Online test payment").assertExists()
        composeRule.onNodeWithText("Payment failed").assertExists()
        composeRule.onNodeWithText("Paid").assertDoesNotExist()
        composeRule.onNodeWithText("Payment: Unavailable").assertDoesNotExist()
    }

    @Test
    fun nextPageAndRefreshUseTheSameInFlightEligibilityAsTheViewModel() {
        val ready = OrderHistoryUiState(
            orders = listOf(OrderSummary(7, "ORD-7", "CREATED", BigDecimal.TEN, null)),
            isLoading = false,
            isLastPage = false,
        )
        val state = mutableStateOf(ready)
        composeRule.setContent {
            MaterialTheme {
                OrderHistoryScreen(
                    state = state.value,
                    onBack = {},
                    onOrderClick = {},
                    onContinueShopping = {},
                    onRetry = {},
                    onRefresh = {},
                    onLoadMore = {},
                    customerRootStyle = true,
                )
            }
        }
        val refresh = composeRule.onNodeWithContentDescription("Refresh orders")
        val nextPage = composeRule.onNodeWithText("Load more")
        refresh.assertIsEnabled()
        nextPage.assertIsEnabled()

        composeRule.runOnIdle { state.value = ready.copy(isRefreshing = true) }
        refresh.assertIsNotEnabled()
        nextPage.assertIsNotEnabled()

        composeRule.runOnIdle { state.value = ready.copy(isLoadingMore = true) }
        refresh.assertIsNotEnabled()
        composeRule.onNodeWithText("Loading more…").assertIsNotEnabled()

        composeRule.runOnIdle { state.value = ready.copy(errorMessage = "More orders could not be loaded.") }
        refresh.assertIsEnabled()
        nextPage.assertIsEnabled()

        composeRule.runOnIdle { state.value = ready.copy(isLoading = true, orders = emptyList()) }
        refresh.assertIsNotEnabled()
        nextPage.assertDoesNotExist()
    }
}
