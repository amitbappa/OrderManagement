package com.thinking.orderapplication.ui.store.catalog

import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductPage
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
    val scroll: CatalogScroll = CatalogScroll(),
)

/** Stable grid anchor and, when pinned to the bottom, the end of the measured viewport. */
data class CatalogScroll(
    val key: String? = null,
    val offset: Int = 0,
    val bottom: CatalogBottom? = null,
) {
    internal fun isPresentIn(page: ProductPage): Boolean =
        key == null || !key.startsWith("product:") ||
            page.products.any { "product:${it.id}" == key && it.active && it.available }
}

data class CatalogBottom(
    val lastKey: String,
    val width: Int,
    val height: Int,
    val fontScale: Float,
)
