package com.thinking.orderapplication.ui.order

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

fun formatOrderDate(
    value: String?,
    locale: Locale = Locale.getDefault(),
): String? {
    if (value.isNullOrBlank()) return null
    return runCatching {
        LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale))
    }.getOrNull()
}

fun formatOrderStatus(status: String): String = when (status) {
    "CREATED" -> "Created"
    "CONFIRMED" -> "Confirmed"
    "SHIPPED" -> "Shipped"
    "DELIVERED" -> "Delivered"
    "CANCELLED" -> "Cancelled"
    else -> status
        .lowercase()
        .replaceFirstChar { it.titlecase() }
}
