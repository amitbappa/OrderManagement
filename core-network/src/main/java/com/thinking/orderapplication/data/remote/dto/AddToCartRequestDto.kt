package com.thinking.orderapplication.data.remote.dto

data class AddToCartRequestDto(
    val productId: Long,
    val quantity: Int,
    val variantId: Long? = null,
    val selectedOptionIds: List<Long>? = null,
)
