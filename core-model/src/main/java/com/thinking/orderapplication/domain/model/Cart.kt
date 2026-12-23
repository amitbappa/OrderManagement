package com.thinking.orderapplication.domain.model

import java.math.BigDecimal

data class Cart(
    val id: Long?,
    val items: List<CartItem>,
    val totalAmount: BigDecimal,
    val marketGroups: List<MarketCartGroup>? = null,
)

data class MarketCheckoutScope(val storeId: Long, val cartId: Long) {
    init { require(storeId > 0 && cartId > 0) }

    companion object {
        const val STORE_ARGUMENT = "marketStoreId"
        const val CART_ARGUMENT = "marketCartId"
        const val SESSION_ARGUMENT = "marketCheckoutOwner"
    }
}

data class MarketCartGroup(
    val scope: MarketCheckoutScope,
    val storeName: String,
    val currency: String,
    val cart: Cart,
)

data class CartItem(
    val id: Long,
    val productId: Long,
    val productName: String,
    val price: BigDecimal,
    val quantity: Int,
    val total: BigDecimal,
    val variantName: String? = null,
)
