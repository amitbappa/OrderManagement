package com.thinking.orderapplication.domain.model

import com.thinking.orderapplication.config.OrderChannel
import java.math.BigDecimal

data class Product(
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
    val orderChannel: OrderChannel = OrderChannel.UNKNOWN,
    val rawOrderChannel: String? = null,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val productType: ProductType = ProductType.UNKNOWN,
    val rawProductType: String? = null,
    val imageUrl: String? = null,
    val available: Boolean = active,
    val customizable: Boolean = false,
    val defaultVariantId: Long? = null,
    val variants: List<ProductVariant> = emptyList(),
    val currency: String? = null,
) {
    val isInStock: Boolean
        get() = stock > 0

    val selectableVariants: List<ProductVariant>
        get() = variants.filter { it.active }

    val orderableVariants: List<ProductVariant>
        get() = variants.filter { it.canOrder }

    fun initialVariant(): ProductVariant? = orderableVariants.firstOrNull { it.id == defaultVariantId }
        ?: orderableVariants.firstOrNull()
}
