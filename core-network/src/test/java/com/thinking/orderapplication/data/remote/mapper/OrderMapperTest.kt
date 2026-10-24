package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.OrderItemResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderPageResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderSummaryResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderDetailsResponseDto
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class OrderMapperTest {

    @org.junit.Test
    fun `preview and final order retain delivery coordinates while legacy missing remains null`() {
        val gson = com.google.gson.Gson()
        for (coordinates in listOf("\"latitude\":22.573,\"longitude\":88.364", "\"latitude\":null,\"longitude\":null")) {
            val address = "{\"addressLine1\":\"Selected delivery\",$coordinates}"
            val preview = gson.fromJson("""{"address":$address,"items":[],"priceBreakdown":{"itemTotal":10,"optionTotal":0,"deliveryFee":0,"handlingFee":0,"tax":0,"discount":0,"payableAmount":10},"currency":"INR","availablePaymentMethods":[]}""", com.thinking.orderapplication.data.remote.dto.CheckoutPreviewResponseDto::class.java).toDomain()
            val final = gson.fromJson("""{"id":1,"orderNumber":"QA","status":"CREATED","totalAmount":10,"shippingAddress":$address}""", com.thinking.orderapplication.data.remote.dto.OrderResponseDto::class.java).toDomain()
            val expected = if (coordinates.contains("null")) null else 22.573
            org.junit.Assert.assertEquals(expected, preview.address?.latitude)
            org.junit.Assert.assertEquals(preview.address, final.shippingAddress)
            org.junit.Assert.assertEquals(if (expected == null) null else 88.364, final.shippingAddress?.longitude)
        }
    }
    @Test
    fun `customer receives only the useful delivery method`() {
        val order = OrderDetailsResponseDto(
            6, "ORD-6", "CONFIRMED", BigDecimal.TEN, null, emptyList(),
            deliveryMethod = "SELLER",
        ).toDomain()
        assertEquals("SELLER", order.deliveryMethod)
    }
    @Test
    fun `delivery PIN maps only for eligible active handoff status`() {
        val active = OrderDetailsResponseDto(
            7, "ORD-7", "SHIPPED", BigDecimal.TEN, null, emptyList(),
            deliveryStatus = "ARRIVED_CUSTOMER", deliveryPin = "123456",
        ).toDomain()
        val delivered = OrderDetailsResponseDto(
            8, "ORD-8", "DELIVERED", BigDecimal.TEN, null, emptyList(),
            deliveryStatus = "DELIVERED", deliveryPin = "654321",
        ).toDomain()
        val malformed = OrderDetailsResponseDto(
            9, "ORD-9", "SHIPPED", BigDecimal.TEN, null, emptyList(),
            deliveryStatus = "TO_CUSTOMER", deliveryPin = "12ab",
        ).toDomain()

        assertEquals("123456", active.deliveryPin)
        assertEquals(null, delivered.deliveryPin)
        assertEquals(null, malformed.deliveryPin)
    }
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
    fun `store fulfillment status maps and unknown values are safe`() {
        val tracked = OrderResponseDto(1, "ORD-1", "CREATED", BigDecimal.TEN, null, storeFulfillmentStatus = "PREPARING").toDomain()
        val legacy = OrderResponseDto(2, "ORD-2", "DELIVERED", BigDecimal.TEN, null, storeFulfillmentStatus = "LEGACY_UNTRACKED").toDomain()
        val unknown = OrderResponseDto(3, "ORD-3", "CREATED", BigDecimal.TEN, null, storeFulfillmentStatus = "FUTURE_STATE").toDomain()
        assertEquals(com.thinking.orderapplication.domain.model.StoreFulfillmentStatus.PREPARING, tracked.storeFulfillmentStatus)
        assertEquals(com.thinking.orderapplication.domain.model.StoreFulfillmentStatus.LEGACY_UNTRACKED, legacy.storeFulfillmentStatus)
        assertEquals(com.thinking.orderapplication.domain.model.StoreFulfillmentStatus.UNKNOWN, unknown.storeFulfillmentStatus)
    }

    @Test
    fun `rider delivery status maps and unknown values are safe`() {
        val assigned = OrderResponseDto(
            1, "ORD-1", "CONFIRMED", BigDecimal.TEN, null,
            deliveryStatus = "ASSIGNED",
        ).toDomain()
        val unknown = OrderSummaryResponseDto(
            2, "ORD-2", "CONFIRMED", BigDecimal.TEN, null,
            deliveryStatus = "FUTURE_STATE",
        ).toDomain()

        assertEquals(com.thinking.orderapplication.domain.model.RiderDeliveryStatus.ASSIGNED, assigned.deliveryStatus)
        assertEquals(com.thinking.orderapplication.domain.model.RiderDeliveryStatus.UNKNOWN, unknown.deliveryStatus)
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

    @Test
    fun `unknown Order enums map to safe UNKNOWN values`() {
        val dto = com.thinking.orderapplication.data.remote.dto.OrderDetailsResponseDto(
            id = 7,
            orderNumber = "ORD-7",
            status = "FUTURE_STATUS",
            totalAmount = BigDecimal.TEN,
            createdAt = null,
            items = emptyList(),
            orderChannel = "FUTURE_CHANNEL",
            orderType = "FUTURE_ORDER_TYPE",
            storeType = "FUTURE_STORE_TYPE",
        )

        val order = dto.toDomain()

        assertEquals(com.thinking.orderapplication.domain.model.OrderStatus.UNKNOWN, order.mappedStatus)
        assertEquals(com.thinking.orderapplication.config.OrderChannel.UNKNOWN, order.orderChannel)
        assertEquals(com.thinking.orderapplication.domain.model.OrderType.UNKNOWN, order.orderType)
        assertEquals(com.thinking.orderapplication.domain.model.StoreType.UNKNOWN, order.storeType)
    }
}
