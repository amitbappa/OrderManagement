package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.OrderItemResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderPageResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderSummaryResponseDto
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class OrderMapperTest {
    @Test
    fun `order and item fields map without recalculating total`() {
        val order = OrderResponseDto(
            id = 7,
            orderNumber = "ORD-123",
            status = "CREATED",
            totalAmount = BigDecimal("40.00"),
            createdAt = "2026-07-30T20:30:00",
            items = listOf(
                OrderItemResponseDto("Keyboard", 2, BigDecimal("20.00")),
            ),
        ).toDomain()

        assertEquals(7L, order.id)
        assertEquals("ORD-123", order.orderNumber)
        assertEquals("CREATED", order.status)
        assertEquals(BigDecimal("40.00"), order.totalAmount)
        assertEquals("Keyboard", order.items.single().productName)
        assertEquals(BigDecimal("20.00"), order.items.single().price)
    }

    @Test
    fun `history page maps backend pagination and money fields`() {
        val page = OrderPageResponseDto(
            content = listOf(
                OrderSummaryResponseDto(
                    8,
                    "ORD-456",
                    "DELIVERED",
                    BigDecimal("75.50"),
                    null,
                ),
            ),
            number = 1,
            totalPages = 2,
            totalElements = 21,
            last = true,
        ).toDomain()

        assertEquals(1, page.page)
        assertEquals(2, page.totalPages)
        assertEquals(21L, page.totalElements)
        assertEquals(true, page.isLast)
        assertEquals(BigDecimal("75.50"), page.orders.single().totalAmount)
        assertEquals(null, page.orders.single().createdAt)
    }
}
