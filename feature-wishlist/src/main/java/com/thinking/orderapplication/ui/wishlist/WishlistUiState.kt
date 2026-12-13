package com.thinking.orderapplication.ui.wishlist

import com.thinking.orderapplication.domain.model.Wishlist
import com.thinking.orderapplication.config.OrderChannel

enum class WishlistFilter(val channel: OrderChannel?) {
    ALL(null), FOOD(OrderChannel.FOOD), MARKET(OrderChannel.MARKET),
}

data class WishlistUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val wishlist: Wishlist? = null,
    val loadErrorMessage: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val removingItem: Pair<OrderChannel, Long>? = null,
    val addingToCartItem: Pair<OrderChannel, Long>? = null,
    val filter: WishlistFilter = WishlistFilter.ALL,
    val showFilters: Boolean = false,
)

data class ProductWishlistUiState(
    val isLoading: Boolean = true,
    val isWishlisted: Boolean = false,
    val isUpdating: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null,
    val isUnavailable: Boolean = false,
)
