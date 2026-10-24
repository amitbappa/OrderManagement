package com.thinking.orderapplication.domain.model

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Locale controls presentation only; the denomination must come from the merchant. */
fun BigDecimal.catalogPrice(currencyCode: String?, locale: Locale = Locale.getDefault()): String {
    val currency = currencyCode?.let { runCatching { Currency.getInstance(it) }.getOrNull() }
        ?: return toPlainString()
    return NumberFormat.getCurrencyInstance(locale).apply {
        this.currency = currency
        minimumFractionDigits = currency.defaultFractionDigits.coerceAtLeast(0)
        maximumFractionDigits = maxOf(minimumFractionDigits, scale())
    }.format(this)
}
