package com.thinking.orderapplication.ui.product.details

import com.thinking.orderapplication.domain.model.catalogPrice
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class CatalogMoneyTest {
    @Test fun `merchant currency overrides device currency and keeps cents`() {
        assertEquals("€12.30", BigDecimal("12.30").catalogPrice("EUR", Locale.US))
        assertEquals("$12.30", BigDecimal("12.30").catalogPrice("USD", Locale.US))
        assertEquals("₹220.00", BigDecimal("220.00").catalogPrice("INR", Locale.US))
    }
    @Test fun `currency precision never rounds away server decimals`() {
        assertEquals("$12.345", BigDecimal("12.345").catalogPrice("USD", Locale.US))
        assertEquals("¥120", BigDecimal("120").catalogPrice("JPY", Locale.US))
    }
    @Test fun `unknown currency remains an undenominated amount without guessed symbols`() {
        assertEquals("12.30", BigDecimal("12.30").catalogPrice(null, Locale.US))
        assertEquals("12.30", BigDecimal("12.30").catalogPrice("bogus", Locale.US))
    }
}
