package com.thinking.orderapplication.ui.common

import java.math.BigDecimal
import java.util.Currency
import java.util.Locale

fun BigDecimal.formatPrice(currency: String? = null): String = buildString {
    append(stripTrailingZeros().toPlainString())
    currency?.takeIf(String::isNotBlank)?.let { append(' ').append(it.currencySymbol()) }
}
private fun String.currencySymbol(): String = uppercase(Locale.ROOT).let {
    runCatching { Currency.getInstance(it).getSymbol(Locale.getDefault()) }.getOrDefault(it)
}
fun quantityLabel(quantity: BigDecimal, unit: String): String = quantity.stripTrailingZeros().toPlainString() + " " + unit
