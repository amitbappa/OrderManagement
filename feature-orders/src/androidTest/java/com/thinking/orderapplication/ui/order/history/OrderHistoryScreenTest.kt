package com.thinking.orderapplication.ui.order.history

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.OrderSummary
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
        composeRule.onNodeWithContentDescription("Confirmed").assertExists()
        composeRule.onNodeWithContentDescription("Open ORD-7").assertExists()
        composeRule.onNodeWithContentDescription("Food orders").assertExists()
        composeRule.onNodeWithContentDescription("Market orders").assertExists()
        assertEquals(7L, openedId)
    }
}
