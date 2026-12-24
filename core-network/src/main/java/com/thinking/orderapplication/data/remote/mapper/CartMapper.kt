package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.CartItemResponseDto
import com.thinking.orderapplication.data.remote.dto.CartResponseDto
import com.thinking.orderapplication.data.remote.dto.MarketBasketResponseDto
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.CartItem
import com.thinking.orderapplication.domain.model.MarketCartGroup
import com.thinking.orderapplication.domain.model.MarketCheckoutScope
import java.math.BigDecimal

fun CartResponseDto.toDomain(): Cart = Cart(
    id = cartId,
    items = items.map(CartItemResponseDto::toDomain),
    totalAmount = totalAmount,
)

fun MarketBasketResponseDto.toDomain(): Cart {
    val storeCarts = groups.map { group ->
        val cart = group.cart.toDomain()
        MarketCartGroup(
            MarketCheckoutScope(group.storeId, requireNotNull(cart.id)),
            group.storeName,
            group.currency,
            cart.copy(items = group.cart.items.map { item ->
                item.toDomain().copy(variantName = item.variantName)
            }),
        )
    }
    require(storeCarts.distinctBy { it.scope.storeId }.size == storeCarts.size)
    require(storeCarts.distinctBy { it.scope.cartId }.size == storeCarts.size)
    val items = storeCarts.flatMap { it.cart.items }
    require(items.distinctBy { it.id }.size == items.size)
    return Cart(id = null, items = items, totalAmount = BigDecimal.ZERO, marketGroups = storeCarts)
}

private fun CartItemResponseDto.toDomain(): CartItem = CartItem(
    id = id,
    productId = productId,
    productName = productName,
    price = price,
    quantity = quantity,
    total = total,
)
