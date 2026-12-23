package com.thinking.orderapplication.ui.cart

import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.MarketCheckoutScope

data class CartUiState(
    val isLoading: Boolean = true,
    val cart: Cart? = null,
    val errorMessage: String? = null,
    val operationMessage: String? = null,
    val updatingItemId: Long? = null,
    val removingItemId: Long? = null,
    val isClearConfirmationVisible: Boolean = false,
    val isClearingCart: Boolean = false,
    val clearCartErrorMessage: String? = null,
    val pendingMarketCheckout: MarketCheckoutScope? = null,
)
