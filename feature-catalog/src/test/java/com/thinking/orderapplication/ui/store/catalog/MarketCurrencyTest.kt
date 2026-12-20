package com.thinking.orderapplication.ui.store.catalog

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.*
import java.math.BigDecimal
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MarketCurrencyTest {
    private val store = Store(
        1, "TEST", "Demo Grocery Counter", StoreType.GROCERY, "GROCERY", null, null, true, true,
        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0, null, null, OrderChannel.MARKET,
        reportedCurrency = "INR",
    )
    private val pack = ProductVariant(
        4, 2, "Default", "sample", BigDecimal("250"), UnitType.GRAM, "GRAM",
        BigDecimal("74.00"), 1, true, true, true, null, null,
    )
    private val product = Product(
        2, "Cereal", null, BigDecimal.TEN, 1, null, null, true, store.id, store.name, OrderChannel.MARKET,
        defaultVariantId = pack.id, variants = listOf(pack),
    )

    @Test fun matchingMerchantUsesSearchFormatterWithSelectedPrice() {
        assertEquals("INR", product.marketCurrency(store))
        assertEquals("USD", product.marketCurrency(store.copy(reportedCurrency = "USD", currency = "USD")))
        assertEquals("$74.00", product.initialVariant()!!.price.catalogPrice("USD", Locale.US))
        assertEquals("74.00", pack.price.catalogPrice(product.marketCurrency(null)))
    }

    @Test fun noLegacyFallbackOrInvalidDenomination() {
        assertNull(store.copy(reportedCurrency = null).marketCurrency())
        assertNull(store.copy(reportedCurrency = "USD").marketCurrency())
        for (code in listOf("", "XXX", "invalid")) {
            assertNull(store.copy(reportedCurrency = code, currency = code).marketCurrency())
        }
    }

    @Test fun rejectCrossStoreCrossChannelAndAmbiguousVariant() {
        assertNull(product.marketCurrency(store.copy(id = 3)))
        assertNull(product.copy(orderChannel = OrderChannel.FOOD).marketCurrency(store))
        assertNull(product.copy(currency = "USD").marketCurrency(store))
        assertNull(product.copy(variants = listOf(pack, pack)).marketCurrency(store))
        assertNull(product.copy(variants = listOf(pack.copy(productId = 7))).marketCurrency(store))
        assertNull(product.copy(variants = listOf(pack.copy(currency = "EUR"))).marketCurrency(store))
    }
}
