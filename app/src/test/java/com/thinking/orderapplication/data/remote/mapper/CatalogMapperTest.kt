package com.thinking.orderapplication.data.remote.mapper

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.dto.ProductResponseDto
import com.thinking.orderapplication.data.remote.dto.ProductVariantResponseDto
import com.thinking.orderapplication.data.remote.dto.CategoryResponseDto
import com.thinking.orderapplication.data.remote.dto.StoreResponseDto
import com.thinking.orderapplication.domain.model.ProductType
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.model.UnitType
import com.thinking.orderapplication.ui.common.resolveImageUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CatalogMapperTest {
    @Test
    fun `category mapping retains store identity and display order`() {
        val category = CategoryResponseDto(
            3, 1, "Market", "Fruit", null, null, 7, true, null, null,
        ).toDomain()

        assertEquals(1L, category.storeId)
        assertEquals("Fruit", category.name)
        assertEquals(7, category.displayOrder)
    }

    @Test
    fun `store mapping preserves raw type and maps unknown safely`() {
        val store = StoreResponseDto(
            1, "NEW", "New Store", "FUTURE_STORE", null, null, true, true,
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 10, null, null,
        ).toDomain()

        assertEquals(StoreType.UNKNOWN, store.type)
        assertEquals("FUTURE_STORE", store.rawType)
    }

    @Test
    fun `product mapping supports legacy nullable catalog fields`() {
        val product = Gson().fromJson(
            """{"id":1,"name":"Legacy","description":null,"price":5,"stock":2,"active":true}""",
            ProductResponseDto::class.java,
        ).toDomain()

        assertNull(product.storeId)
        assertNull(product.categoryId)
        assertNull(product.imageUrl)
        assertTrue(product.variants.isEmpty())
        assertEquals(ProductType.UNKNOWN, product.productType)
    }

    @Test
    fun `variant mapping preserves unknown unit and selects backend default`() {
        val variant = ProductVariantResponseDto(
            4, 1, "Special", "SKU", BigDecimal.ONE, "FUTURE_UNIT",
            BigDecimal("9.00"), 3, true, true, true, null, null,
        )
        val product = ProductResponseDto(
            1, "Item", null, BigDecimal("8.00"), 5, null, null, true,
            defaultVariantId = 4,
            productType = "FUTURE_PRODUCT",
            variants = listOf(variant),
        ).toDomain()

        assertEquals(UnitType.UNKNOWN, product.variants.single().unitType)
        assertEquals("FUTURE_UNIT", product.variants.single().rawUnitType)
        assertEquals(ProductType.UNKNOWN, product.productType)
        assertEquals(4L, product.initialVariant()?.id)
        assertEquals(BigDecimal("9.00"), product.initialVariant()?.price)
    }

    @Test
    fun `first available variant is selected when default is invalid`() {
        val unavailableDefault = variant(1, default = true, available = false)
        val available = variant(2, default = false, available = true)
        val product = ProductResponseDto(
            1, "Item", null, BigDecimal.ONE, 1, null, null, true,
            defaultVariantId = 1,
            variants = listOf(unavailableDefault, available),
        ).toDomain()

        assertEquals(2L, product.initialVariant()?.id)
    }

    @Test
    fun `active unavailable variants remain selectable and inactive variants are hidden`() {
        val available = variant(1, default = true, available = true, price = "249.00", stock = 50)
        val unavailable = variant(2, default = false, available = false, price = "449.00", stock = 0)
        val inactive = variant(3, default = false, available = false, active = false, stock = 0)
        val product = ProductResponseDto(
            1, "Pizza", null, BigDecimal("249.00"), 50, null, null, true,
            defaultVariantId = 1,
            variants = listOf(available, unavailable, inactive),
        ).toDomain()

        assertEquals(listOf(1L, 2L), product.selectableVariants.map { it.id })
        assertEquals(listOf(1L), product.orderableVariants.map { it.id })
        assertEquals("Variant 2 — ₹449 — Out of stock", product.selectableVariants[1].selectionLabel)
    }

    @Test
    fun `image resolver handles relative absolute blank and null paths`() {
        val base = "http://10.0.2.2:8080/"
        assertEquals("http://10.0.2.2:8080/images/a.png", resolveImageUrl("/images/a.png", base))
        assertEquals("https://cdn.example/a.png", resolveImageUrl("https://cdn.example/a.png", base))
        assertNull(resolveImageUrl("  ", base))
        assertNull(resolveImageUrl(null, base))
    }

    private fun variant(
        id: Long,
        default: Boolean,
        available: Boolean,
        active: Boolean = true,
        price: String = "1.00",
        stock: Int = 2,
    ) = ProductVariantResponseDto(
        id, 1, "Variant $id", "SKU-$id", BigDecimal.ONE, "PIECE", BigDecimal(price),
        stock, default, active, available, null, null,
    )
}
