package com.thinking.orderapplication.ui.wishlist

import com.thinking.orderapplication.domain.model.Wishlist

data class WishlistUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val wishlist: Wishlist? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val removingProductId: Long? = null,
    val addingToCartProductId: Long? = null,
)

data class ProductWishlistUiState(
    val isLoading: Boolean = true,
    val isWishlisted: Boolean = false,
    val isUpdating: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null,
)
