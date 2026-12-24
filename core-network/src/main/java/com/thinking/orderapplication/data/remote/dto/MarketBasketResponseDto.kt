package com.thinking.orderapplication.data.remote.dto

data class MarketBasketResponseDto(val groups: List<MarketCartGroupDto>)

data class MarketCartGroupDto(
    val storeId: Long,
    val storeName: String,
    val currency: String,
    val cart: CartResponseDto,
)
