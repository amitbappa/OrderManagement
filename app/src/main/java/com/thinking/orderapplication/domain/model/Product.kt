package com.thinking.orderapplication.domain.model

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
) {
    val isInStock: Boolean
        get() = stock > 0
}
