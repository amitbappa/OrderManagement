package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.ProductResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ProductMapperTest {
    @Test
    fun `DTO fields map to domain without losing price precision`() {
        val dto = ProductResponseDto(
            id = 10,
            name = "Keyboard",
            description = "Wireless mechanical keyboard",
            price = BigDecimal("4999.00"),
            stock = 20,
            createdAt = "2026-07-30T20:30:00",
            updatedAt = "2026-07-30T20:30:00",
            active = true,
        )

        val product = dto.toDomain()

        assertEquals(dto.id, product.id)
        assertEquals(dto.name, product.name)
        assertEquals(dto.description, product.description)
        assertEquals(BigDecimal("4999.00"), product.price)
        assertEquals(dto.stock, product.stock)
        assertEquals(dto.createdAt, product.createdAt)
        assertEquals(dto.updatedAt, product.updatedAt)
        assertEquals(dto.active, product.active)
        assertTrue(product.isInStock)
    }

    @Test
    fun `nullable fields and out of stock map safely`() {
        val product = ProductResponseDto(
            id = 11,
            name = "Mouse",
            description = null,
            price = BigDecimal("999"),
            stock = 0,
            createdAt = null,
            updatedAt = null,
            active = false,
        ).toDomain()

        assertNull(product.description)
        assertNull(product.createdAt)
        assertNull(product.updatedAt)
        assertFalse(product.isInStock)
    }
}
