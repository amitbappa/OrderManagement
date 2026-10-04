package com.thinking.orderapplication.ui.order

import com.thinking.orderapplication.domain.model.RiderDeliveryStatus

fun customerDeliveryLabel(status: RiderDeliveryStatus): String? = status.customerLabel

fun riderDeliverySteps(status: RiderDeliveryStatus): List<String> = when (status) {
    RiderDeliveryStatus.ASSIGNED -> listOf("Delivery partner assigned")
    RiderDeliveryStatus.ACCEPTED -> listOf("✓ Delivery partner assigned", "Delivery partner confirmed")
    RiderDeliveryStatus.TO_RESTAURANT,
    RiderDeliveryStatus.ARRIVED_RESTAURANT,
    RiderDeliveryStatus.WAITING_FOR_ORDER -> listOf(
        "✓ Delivery partner assigned",
        "Delivery partner is collecting your order",
    )
    RiderDeliveryStatus.PICKED_UP -> listOf(
        "✓ Delivery partner assigned",
        "✓ Delivery partner confirmed",
        "Picked up from store",
    )
    RiderDeliveryStatus.TO_CUSTOMER,
    RiderDeliveryStatus.OUT_FOR_DELIVERY,
    RiderDeliveryStatus.ARRIVED_CUSTOMER,
    RiderDeliveryStatus.PAYMENT_PENDING,
    RiderDeliveryStatus.DELIVERY_CONFIRMATION -> listOf(
        "✓ Delivery partner assigned",
        "✓ Delivery partner confirmed",
        "✓ Picked up from store",
        status.customerLabel ?: "Out for delivery",
    )
    RiderDeliveryStatus.DELIVERED -> listOf(
        "✓ Delivery partner assigned",
        "✓ Delivery partner confirmed",
        "✓ Picked up from store",
        "✓ Out for delivery",
        "Delivered",
    )
    RiderDeliveryStatus.REJECTED,
    RiderDeliveryStatus.CANCELLED,
    RiderDeliveryStatus.FAILED,
    RiderDeliveryStatus.RETURN_REQUIRED,
    RiderDeliveryStatus.RETURNED,
    RiderDeliveryStatus.UNKNOWN -> emptyList()
}
