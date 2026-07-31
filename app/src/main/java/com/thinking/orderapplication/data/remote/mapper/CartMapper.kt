package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.CartItemResponseDto
import com.thinking.orderapplication.data.remote.dto.CartResponseDto
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.CartItem

fun CartResponseDto.toDomain(): Cart = Cart(
    id = cartId,
    items = items.map(CartItemResponseDto::toDomain),
    totalAmount = totalAmount,
)

private fun CartItemResponseDto.toDomain(): CartItem = CartItem(
    id = id,
    productId = productId,
    productName = productName,
    price = price,
    quantity = quantity,
    total = total,
)
