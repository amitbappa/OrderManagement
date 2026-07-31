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
                    4,
                    5,
                    "Laptop",
                    null,
                    BigDecimal("55000.00"),
                    0,
                    true,
                    false,
                    null,
                ),
            ),
            1,
        ).toDomain()

        assertEquals(4L, wishlist.items.single().id)
        assertEquals(5L, wishlist.items.single().productId)
        assertEquals(BigDecimal("55000.00"), wishlist.items.single().price)
        assertEquals(0, wishlist.items.single().stock)
        assertEquals(false, wishlist.items.single().inStock)
        assertNull(wishlist.items.single().description)
        assertTrue(wishlist.contains(5))
    }
}
