package com.thinking.orderapplication.ui.order

import com.thinking.orderapplication.domain.model.RiderDeliveryStatus

fun customerDeliveryLabel(status: RiderDeliveryStatus): String? = status.customerLabel

fun riderDeliverySteps(status: RiderDeliveryStatus): List<String> = when (status) {
    RiderDeliveryStatus.ASSIGNED -> listOf("Delivery partner assigned")
    RiderDeliveryStatus.ACCEPTED -> listOf("✓ Delivery partner assigned", "Delivery partner confirmed")
    RiderDeliveryStatus.PICKED_UP -> listOf(
        "✓ Delivery partner assigned",
        "✓ Delivery partner confirmed",
        "Picked up from store",
    )
    RiderDeliveryStatus.OUT_FOR_DELIVERY -> listOf(
        "✓ Delivery partner assigned",
        "✓ Delivery partner confirmed",
        "✓ Picked up from store",
        "Out for delivery",
    )
    RiderDeliveryStatus.DELIVERED -> listOf(
        "✓ Delivery partner assigned",
        "✓ Delivery partner confirmed",
        "✓ Picked up from store",
        "✓ Out for delivery",
        "Delivered",
    )
    RiderDeliveryStatus.CANCELLED, RiderDeliveryStatus.UNKNOWN -> emptyList()
}
