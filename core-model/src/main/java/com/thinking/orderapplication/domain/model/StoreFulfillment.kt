package com.thinking.orderapplication.domain.model

enum class StoreFulfillmentStatus(val customerLabel: String?) {
    LEGACY_UNTRACKED(null), PENDING_ACCEPTANCE("Waiting for store confirmation"),
    ACCEPTED("Order accepted"), PREPARING("Preparing your order"),
    READY_FOR_PICKUP("Ready for delivery"), REJECTED("Rejected by store"), UNKNOWN(null);

    companion object {
        fun fromBackendValue(raw: String?): StoreFulfillmentStatus = entries.firstOrNull { it.name == raw } ?: UNKNOWN
    }

    val isTracked: Boolean get() = this != LEGACY_UNTRACKED && this != UNKNOWN
}
