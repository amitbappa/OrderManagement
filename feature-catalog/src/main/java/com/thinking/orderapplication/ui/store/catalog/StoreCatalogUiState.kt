package com.thinking.orderapplication.ui.store.catalog

import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.Store

data class StoreCatalogUiState(
    val disclosures: Map<String, String> = emptyMap(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val store: Store? = null,
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val products: List<Product> = emptyList(),
    val currentPage: Int = 0,
    val isLastPage: Boolean = true,
    val errorMessage: String? = null,
)
