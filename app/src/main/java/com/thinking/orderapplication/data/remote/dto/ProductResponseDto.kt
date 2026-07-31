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
)
