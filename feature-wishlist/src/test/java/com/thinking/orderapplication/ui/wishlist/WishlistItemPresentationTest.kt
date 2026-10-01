package com.thinking.orderapplication.ui.wishlist

import com.thinking.orderapplication.domain.model.WishlistItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class WishlistItemPresentationTest {

    @Test
    fun `stored Large variant displays Large authoritative price not default`() {
        val presentation = item(
            selectedVariantId = 12,
            selectedVariantName = "Large",
            price = "725.00",
        ).presentation()

        assertEquals("Large", presentation.variantName)
        assertEquals(BigDecimal("725.00"), presentation.price)
    }

    @Test
    fun `legacy null variant keeps product fallback without fake label`() {
        val presentation = item().presentation()

        assertNull(presentation.variantName)
        assertEquals(BigDecimal("550.00"), presentation.price)
    }

    @Test
    fun `stale or out of stock stored variant is safe and not cart eligible`() {
        val unavailable = item(
            selectedVariantId = 13,
            selectedVariantName = "Extra Large",
            price = "900.00",
            stock = 0,
            inStock = false,
            available = false,
        ).presentation()

        assertEquals("Extra Large", unavailable.variantName)
        assertEquals("Unavailable", unavailable.availabilityText)
        assertFalse(unavailable.canAddToCart)
    }

    @Test
    fun `in stock presentation is compact`() {
        assertEquals("In stock · 118", item(stock = 118).presentation().availabilityText)
    }

    private fun item(
        selectedVariantId: Long? = null,
        selectedVariantName: String? = null,
        price: String = "550.00",
        stock: Int = 5,
        inStock: Boolean = true,
        available: Boolean = true,
    ) = WishlistItem(
        id = 1,
        productId = 5,
        productName = "Pizza",
        description = null,
        price = BigDecimal(price),
        stock = stock,
        active = true,
        inStock = inStock,
        addedAt = null,
        selectedVariantId = selectedVariantId,
        selectedVariantName = selectedVariantName,
        available = available,
    )
}
