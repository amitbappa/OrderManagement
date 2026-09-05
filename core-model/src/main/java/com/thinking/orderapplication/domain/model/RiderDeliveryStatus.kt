package com.thinking.orderapplication.domain.model

enum class RiderDeliveryStatus(val customerLabel: String?) {
    ASSIGNED("Delivery partner assigned"),
    ACCEPTED("Delivery partner confirmed"),
    PICKED_UP("Picked up from store"),
    OUT_FOR_DELIVERY("Out for delivery"),
    DELIVERED("Delivered"),
    CANCELLED(null),
    UNKNOWN(null);

    companion object {
        fun fromBackendValue(raw: String?): RiderDeliveryStatus =
            entries.firstOrNull { it.name == raw } ?: UNKNOWN
    }

    val isCustomerVisible: Boolean get() = customerLabel != null
}
