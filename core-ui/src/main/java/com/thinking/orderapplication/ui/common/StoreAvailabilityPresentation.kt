package com.thinking.orderapplication.ui.common

import com.thinking.orderapplication.domain.model.StoreAvailability
import com.thinking.orderapplication.domain.model.StoreAvailabilityReason
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Uses evaluated availability, never acceptingOrders or the device clock as an open-state proxy. */
fun StoreAvailability?.statusLabel(): String {
    val availability = this ?: return "Availability unknown"
    if (availability.reason in setOf(StoreAvailabilityReason.UNKNOWN, StoreAvailabilityReason.INVALID_SCHEDULE)) {
        return "Availability unknown"
    }
    if (availability.available) return "Open"
    val message = when (availability.reason) {
        StoreAvailabilityReason.TEMPORARILY_UNAVAILABLE -> availability.customerMessage.ifBlank { "Temporarily unavailable" }
        StoreAvailabilityReason.NOT_ACCEPTING_ORDERS -> availability.customerMessage.ifBlank { "Ordering unavailable" }
        StoreAvailabilityReason.AVAILABLE -> "Ordering unavailable"
        else -> availability.customerMessage.ifBlank { "Closed" }
    }
    if (availability.reason == StoreAvailabilityReason.TEMPORARILY_UNAVAILABLE) return message
    val next = availability.nextOpenAt?.let { value ->
        runCatching {
            DateTimeFormatter.ofPattern("EEE h:mm a", Locale.getDefault())
                .format(Instant.parse(value).atZone(ZoneId.of(availability.timeZone)))
        }.getOrNull()
    }
    return if (next != null) "Closed · Opens $next" else message
}

/** Schedule information is not a second evaluation of whether orders are currently accepted. */
fun StoreAvailability.scheduleLabel(): String = if (currentDayHours.isEmpty()) {
    "No opening hours listed for today"
} else {
    "Scheduled today ($timeZone): " + currentDayHours.joinToString(", ") { interval ->
        "${interval.openTime}–${interval.closeTime}" + if (interval.overnight) " (next day)" else ""
    }
}
