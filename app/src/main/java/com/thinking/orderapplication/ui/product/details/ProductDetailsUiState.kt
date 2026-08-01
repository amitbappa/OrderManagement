package com.thinking.orderapplication.ui.product.details

import com.thinking.orderapplication.domain.model.Product

data class ProductDetailsUiState(
    val isLoading: Boolean = true,
    val product: Product? = null,
    val errorMessage: String? = null,
    val quantity: Int = 1,
    val isAddingToCart: Boolean = false,
    val addToCartMessage: String? = null,
    val addToCartError: String? = null,
    val selectedVariantId: Long? = null,
    val showCartForConflict: Boolean = false,
)
