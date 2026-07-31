package com.thinking.orderapplication.ui.product.list

import com.thinking.orderapplication.domain.model.Product

data class ProductListUiState(
    val isLoading: Boolean = true,
    val products: List<Product> = emptyList(),
    val errorMessage: String? = null,
)
