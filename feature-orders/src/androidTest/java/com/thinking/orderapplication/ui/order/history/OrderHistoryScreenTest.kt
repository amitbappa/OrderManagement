package com.thinking.orderapplication.ui.order.history

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
                        orders = listOf(OrderSummary(7, "ORD-7", "CONFIRMED", BigDecimal.TEN, null)),
                        isLoading = false,
                    ),
                    onBack = {},
                    onOrderClick = { openedId = it.id },
                    onContinueShopping = {},
                    onRetry = {},
                    onRefresh = {},
                    onLoadMore = {},
                )
            }
        }

        composeRule.onNodeWithText("ORD-7").performClick()
        assertEquals(7L, openedId)
    }
}
