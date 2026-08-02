package com.thinking.orderapplication.ui.common

import java.math.BigDecimal

fun BigDecimal.formatPrice(currency: String? = null): String = buildString {
    append(stripTrailingZeros().toPlainString())
    currency?.takeIf(String::isNotBlank)?.let { append(' ').append(it) }
}
fun quantityLabel(quantity: BigDecimal, unit: String): String = quantity.stripTrailingZeros().toPlainString() + " " + unit
