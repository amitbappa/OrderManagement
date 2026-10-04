package com.thinking.orderapplication.domain.model

enum class RiderDeliveryStatus(val customerLabel: String?) {
    ASSIGNED("Delivery partner assigned"),
    ACCEPTED("Delivery partner confirmed"),
    TO_RESTAURANT("Delivery partner is heading to the store"),
    ARRIVED_RESTAURANT("Delivery partner reached the store"),
    WAITING_FOR_ORDER("Delivery partner is waiting for your order"),
    PICKED_UP("Picked up from store"),
    TO_CUSTOMER("On the way to you"),
    OUT_FOR_DELIVERY("Out for delivery"),
    ARRIVED_CUSTOMER("Delivery partner has reached your location"),
    PAYMENT_PENDING("Waiting for Cash on Delivery confirmation"),
    DELIVERY_CONFIRMATION("Ready for handoff confirmation"),
    DELIVERED("Delivered"),
    REJECTED(null),
    CANCELLED(null),
    FAILED(null),
    RETURN_REQUIRED(null),
    RETURNED(null),
    UNKNOWN(null);

    companion object {
        fun fromBackendValue(raw: String?): RiderDeliveryStatus =
            entries.firstOrNull { it.name == raw } ?: UNKNOWN
    }

    val isCustomerVisible: Boolean get() = customerLabel != null
    val isPinHandoffActive: Boolean get() = this in setOf(
        TO_CUSTOMER, OUT_FOR_DELIVERY, ARRIVED_CUSTOMER, PAYMENT_PENDING, DELIVERY_CONFIRMATION,
    )
}
