package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.UnitType
import com.thinking.orderapplication.domain.model.catalogPrice
import com.thinking.orderapplication.ui.common.resolveImageUrl
import java.net.URI
import java.util.Currency

internal sealed class SearchResult(val key: String) {
    class Heading(key: String, val text: String) : SearchResult(key)
    class Merchant(val store: Store) : SearchResult("store-${store.orderChannel}-${store.id}")
    class Item(val product: Product, val offer: SearchOffer?) :
        SearchResult("product-${product.orderChannel}-${product.id}")
}

internal data class SearchOffer(val quantity: String, val price: String)

// Use the exact default selection linked by navigation. Never substitute a different
// variant, product base price, inventory count, or a locale-derived denomination.
internal fun Product.searchOffer(merchant: Store?): SearchOffer? {
    if (merchant == null || merchant.id != storeId || merchant.orderChannel != orderChannel ||
        orderChannel !in setOf(OrderChannel.FOOD, OrderChannel.MARKET)
    ) return null
    val code = merchant.reportedCurrency?.takeIf { it == merchant.currency } ?: return null
    val denomination = runCatching { Currency.getInstance(code) }.getOrNull() ?: return null
    if (denomination.defaultFractionDigits < 0 || currency != null && currency != code) return null
    val variant = variants.singleOrNull { it.isDefault } ?: return null
    if (!variant.active || variant.id != defaultVariantId || variant.productId != id ||
        variants.count { it.id == variant.id } != 1 || variant.currency != null && variant.currency != code ||
        variant.price.signum() < 0 || variant.quantityValue.signum() <= 0 || variant.unitType == UnitType.UNKNOWN
    ) return null
    return SearchOffer(variant.displayLabel, variant.price.catalogPrice(code))
}

internal fun CustomerSearchUiState.results(): List<SearchResult> = buildList {
    val merchants = stores.associateBy { it.orderChannel to it.id }
    val food = filter == CustomerSearchFilter.FOOD
    val shops = visibleStores
    val items = visibleProducts
    if (shops.isNotEmpty()) add(SearchResult.Heading("stores", if (food) "Restaurants" else "Stores"))
    shops.forEach { add(SearchResult.Merchant(it)) }
    if (items.isNotEmpty()) add(SearchResult.Heading("products", if (food) "Dishes" else "Products"))
    items.forEach { product ->
        val store = product.storeId?.let { merchants[product.orderChannel to it] }
        add(SearchResult.Item(product, product.searchOffer(store)))
    }
}

// Restrict catalog thumbnails to the configured secure origin and the existing
// synthetic photo source. Do not follow arbitrary hosts supplied in product text.
internal fun searchPhoto(value: String?, baseUrl: String): String? {
    val resolved = resolveImageUrl(value, baseUrl) ?: return null
    val uri = runCatching { URI(resolved) }.getOrNull() ?: return null
    if (uri.scheme != "https" || uri.host == null || uri.rawUserInfo != null) return null
    val base = runCatching { URI(baseUrl) }.getOrNull()
    val sameOrigin = base?.scheme == "https" && uri.host == base.host && uri.port == base.port
    val catalogPhoto = uri.host == "images.unsplash.com" && uri.port == -1 && uri.path.startsWith("/photo-")
    return resolved.takeIf { sameOrigin || catalogPhoto }
}
