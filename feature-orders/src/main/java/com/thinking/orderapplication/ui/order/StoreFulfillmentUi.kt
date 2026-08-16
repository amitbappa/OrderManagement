package com.thinking.orderapplication.ui.order

import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.StoreFulfillmentStatus

fun customerFulfillmentLabel(status: StoreFulfillmentStatus, overall: OrderStatus): String? =
    if (status.isTracked && overall !in setOf(OrderStatus.SHIPPED, OrderStatus.DELIVERED, OrderStatus.CANCELLED)) {
        status.customerLabel
    } else null

fun storeFulfillmentSteps(status: StoreFulfillmentStatus): List<String> = when (status) {
    StoreFulfillmentStatus.PENDING_ACCEPTANCE -> listOf("Waiting for store confirmation")
    StoreFulfillmentStatus.ACCEPTED -> listOf("✓ Waiting for store confirmation", "Order accepted")
    StoreFulfillmentStatus.PREPARING -> listOf("✓ Waiting for store confirmation", "✓ Order accepted", "Preparing your order")
    StoreFulfillmentStatus.READY_FOR_PICKUP -> listOf("✓ Waiting for store confirmation", "✓ Order accepted", "✓ Preparing your order", "Ready for delivery")
    StoreFulfillmentStatus.REJECTED -> listOf("Rejected by store")
    StoreFulfillmentStatus.LEGACY_UNTRACKED, StoreFulfillmentStatus.UNKNOWN -> emptyList()
}
