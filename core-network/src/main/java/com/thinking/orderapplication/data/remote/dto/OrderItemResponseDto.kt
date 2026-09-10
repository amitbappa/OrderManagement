package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class OrderItemResponseDto(
    val productName: String,
    val quantity: Int,
    val price: BigDecimal,
    val productId: Long? = null,
    val variantId: Long? = null,
    val variantName: String? = null,
    val imageUrl: String? = null,
    val quantityValue: BigDecimal? = null,
    val unitType: String? = null,
    val unitPrice: BigDecimal? = null,
    val optionTotal: BigDecimal? = null,
    val lineTotal: BigDecimal? = null,
    val selectedOptions: List<SelectedOptionSnapshotResponseDto>? = null,
    val id: Long? = null,
)
