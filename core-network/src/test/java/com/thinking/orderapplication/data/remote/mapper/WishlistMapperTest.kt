package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.WishlistItemResponseDto
import com.thinking.orderapplication.data.remote.dto.WishlistResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class WishlistMapperTest {
    @Test
    fun `wishlist item maps identifiers price stock and optional fields`() {
        val wishlist = WishlistResponseDto(
            1,
            2,
            listOf(
                WishlistItemResponseDto(
                    wishlistItemId = 4,
                    productId = 5,
                    productName = "Laptop",
                    description = null,
                    price = BigDecimal("725.00"),
                    stock = 0,
                    active = true,
                    inStock = false,
                    addedAt = null,
                    selectedVariantId = 12,
                    selectedVariantName = "Large",
                    available = false,
                ),
            ),
            1,
        ).toDomain()

        assertEquals(4L, wishlist.items.single().id)
        assertEquals(5L, wishlist.items.single().productId)
        assertEquals(BigDecimal("725.00"), wishlist.items.single().price)
        assertEquals(0, wishlist.items.single().stock)
        assertEquals(false, wishlist.items.single().inStock)
        assertEquals(12L, wishlist.items.single().selectedVariantId)
        assertEquals("Large", wishlist.items.single().selectedVariantName)
        assertEquals(false, wishlist.items.single().available)
        assertNull(wishlist.items.single().description)
        assertTrue(wishlist.contains(5))
    }
}
