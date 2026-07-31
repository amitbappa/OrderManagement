package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.CartItemResponseDto
import com.thinking.orderapplication.data.remote.dto.CartResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class CartMapperTest {
    @Test
    fun `cart and item totals map without recalculation`() {
        val dto = CartResponseDto(
            cartId = 2,
            items = listOf(
                CartItemResponseDto(
                    id = 4,
                    productId = 10,
                    productName = "Keyboard",
                    price = BigDecimal("20.00"),
                    quantity = 3,
                    total = BigDecimal("60.00"),
                ),
            ),
            totalAmount = BigDecimal("60.00"),
        )

        val cart = dto.toDomain()

        assertEquals(BigDecimal("60.00"), cart.totalAmount)
        assertEquals(BigDecimal("60.00"), cart.items.single().total)
        assertEquals(BigDecimal("20.00"), cart.items.single().price)
        assertEquals(3, cart.items.single().quantity)
    }

    @Test
    fun `empty cart preserves nullable backend cart ID`() {
        val cart = CartResponseDto(
            cartId = null,
            items = emptyList(),
            totalAmount = BigDecimal.ZERO,
        ).toDomain()

        assertNull(cart.id)
        assertEquals(emptyList<Any>(), cart.items)
        assertEquals(BigDecimal.ZERO, cart.totalAmount)
    }
}
