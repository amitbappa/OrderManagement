package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class ProductResponseDto(
    val id: Long,
    val name: String,
    val description: String?,
    val price: BigDecimal,
    val stock: Int,
    val createdAt: String?,
    val updatedAt: String?,
    val active: Boolean,
    val storeId: Long? = null,
    val storeName: String? = null,
    val orderChannel: String? = null,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val productType: String? = null,
    val imageUrl: String? = null,
    val available: Boolean? = null,
    val customizable: Boolean? = null,
    val defaultVariantId: Long? = null,
    val variants: List<ProductVariantResponseDto>? = null,
)

data class ProductVariantResponseDto(
    val id: Long,
    val productId: Long,
    val name: String,
    val sku: String,
    val quantityValue: BigDecimal,
    val unitType: String,
    val price: BigDecimal,
    val stock: Int,
    val defaultVariant: Boolean,
    val active: Boolean,
    val available: Boolean,
    val createdAt: String?,
    val updatedAt: String?,
)

data class ProductPageResponseDto(
    val content: List<ProductResponseDto> = emptyList(),
    val number: Int = 0,
    val size: Int = 20,
    val totalElements: Long = 0,
    val totalPages: Int = 0,
    val first: Boolean = true,
    val last: Boolean = true,
    val empty: Boolean = content.isEmpty(),
)
