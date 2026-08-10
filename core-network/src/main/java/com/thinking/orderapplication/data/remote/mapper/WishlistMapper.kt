package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.WishlistItemResponseDto
import com.thinking.orderapplication.data.remote.dto.WishlistResponseDto
import com.thinking.orderapplication.domain.model.Wishlist
import com.thinking.orderapplication.domain.model.WishlistItem
import com.thinking.orderapplication.config.OrderChannel

fun WishlistResponseDto.toDomain(): Wishlist = Wishlist(
    id = wishlistId,
    userId = userId,
    items = items.map(WishlistItemResponseDto::toDomain),
    totalItems = totalItems,
)

private fun WishlistItemResponseDto.toDomain(): WishlistItem = WishlistItem(
    id = wishlistItemId,
    productId = productId,
    selectedVariantId = selectedVariantId,
    selectedVariantName = selectedVariantName,
    productName = productName,
    description = description,
    price = price,
    stock = stock,
    active = active,
    inStock = inStock,
    available = available,
    addedAt = addedAt,
    orderChannel = OrderChannel.fromBackendValue(orderChannel),
    rawOrderChannel = orderChannel,
)
