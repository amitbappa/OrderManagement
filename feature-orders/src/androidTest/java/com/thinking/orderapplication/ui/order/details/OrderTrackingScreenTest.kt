package com.thinking.orderapplication.ui.order.details

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.OrderStatusHistoryEntry
import com.thinking.orderapplication.domain.model.ShipmentTracking
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class OrderTrackingScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val shippedAt = "2026-12-15T10:21:00"
    private val shippedOrder = Order(
        id = 9926,
        orderNumber = "MARKET-9926",
        status = "SHIPPED",
        totalAmount = BigDecimal("305.00"),
        createdAt = "2026-12-15T09:39:00",
        items = emptyList(),
        mappedStatus = OrderStatus.SHIPPED,
        orderChannel = OrderChannel.MARKET,
    )
    private val shipment = ShipmentTracking(
        id = 1,
        orderId = shippedOrder.id,
        trackingNumber = "REVIEW-SHIP-9926",
        carrier = "Fixture Delivery",
        shippedAt = shippedAt,
        deliveredAt = null,
    )
    private val state = OrderDetailsUiState(
        isLoading = false,
        order = shippedOrder,
        history = listOf(OrderStatusHistoryEntry(OrderStatus.SHIPPED, "SHIPPED", shippedAt)),
    )

    @Test
    fun shippedOrderShowsShipmentAndTimelineWithoutDeliveryTimestampOrUnavailableMessage() {
        showTracking(state.copy(tracking = shipment))

        composeRule.onNodeWithText("Carrier: Fixture Delivery").assertExists()
        composeRule.onNodeWithText("Tracking number: REVIEW-SHIP-9926").assertExists()
        composeRule.onNodeWithText("Shipped: $shippedAt").assertExists()
        composeRule.onNodeWithText("Delivered:", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Tracking is not available yet.").assertDoesNotExist()
        composeRule.onNodeWithText("Tracking is unavailable for this order.").assertDoesNotExist()
        composeRule.onNodeWithText("Order timeline").assertExists()
        composeRule.onNodeWithText("SHIPPED", useUnmergedTree = true).assertExists()
    }

    @Test
    fun missingShipmentKeepsUnavailableMessageAndIndependentTimeline() {
        showTracking(state.copy(trackingMessage = "Tracking is unavailable for this order."))

        composeRule.onNodeWithText("Tracking is unavailable for this order.").assertExists()
        composeRule.onNodeWithText("Tracking number:", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Order timeline").assertExists()
        composeRule.onNodeWithText("SHIPPED", useUnmergedTree = true).assertExists()
    }

    @Test
    fun deliveredShipmentShowsItsDeliveryTimestampWithoutInventingOrderEvents() {
        val deliveredAt = "2026-12-15T10:43:00"
        showTracking(
            state.copy(
                order = shippedOrder.copy(status = "DELIVERED", mappedStatus = OrderStatus.DELIVERED),
                tracking = shipment.copy(deliveredAt = deliveredAt),
                history = emptyList(),
            ),
        )

        composeRule.onNodeWithText("Tracking number: REVIEW-SHIP-9926").assertExists()
        composeRule.onNodeWithText("Delivered: $deliveredAt").assertExists()
        composeRule.onNodeWithText("Tracking is not available yet.").assertDoesNotExist()
        composeRule.onNodeWithText("Order timeline").assertDoesNotExist()
    }

    private fun showTracking(uiState: OrderDetailsUiState) {
        composeRule.setContent {
            OrderTrackingScreen(
                state = uiState,
                onBack = {},
                refresh = {},
                bazaarilla = true,
            )
        }
    }
}
