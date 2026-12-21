package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.app.navigation.R
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.shortLabel
import com.thinking.orderapplication.ui.product.list.ProductCard
import com.thinking.orderapplication.ui.store.list.StoreCard
import com.thinking.orderapplication.ui.theme.BazaarillaDesign as Design

@Composable
internal fun HomeMerchantShelf(
    stores: List<Store>,
    imageBaseUrl: String,
    tag: (Store) -> String,
    onStore: (Store) -> Unit,
    availabilityLabel: @Composable (Store) -> String? = { null },
    market: Boolean = false,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = Design.spacingSmall
        val minWidth = 112.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val columns = ((maxWidth + gap) / (minWidth + gap)).toInt().coerceIn(1, 3)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            stores.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { store ->
                        Box(Modifier.weight(1f).testTag(tag(store))) {
                            // FOOD already uses its accepted merchant image contract. New MARKET cards
                            // use the verified Search photo policy and the same neutral fallback.
                            val shown = if (market) store.copy(imageUrl = searchPhoto(store.imageUrl, imageBaseUrl)) else store
                            StoreCard(shown, imageBaseUrl, availabilityLabel(store), photoLed = true,
                                photoHeight = 68.dp, market = market, homeCompact = true) { onStore(store) }
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private fun marketProductKey(product: Product) = "market-home-product-${product.id}"

internal fun MarketHomeDiscoveryState.itemKeys(): List<String> =
    listOf("market-discovery-stores", "market-discovery-products-status") + visibleProducts.map { marketProductKey(it.first) }

internal fun LazyListScope.marketHomeDiscovery(
    state: MarketHomeDiscoveryState,
    imageBaseUrl: String,
    onRetry: () -> Unit,
    onBrowse: () -> Unit,
    onSearch: () -> Unit,
    onStore: (Store) -> Unit,
    onProduct: (Product) -> Unit,
) {
    item(key = "market-discovery-stores") {
        Column(Modifier.fillMaxWidth().padding(horizontal = Design.screenInset),
            verticalArrangement = Arrangement.spacedBy(Design.spacingSmall)) {
            HomeDiscoveryHeading(R.string.home_explore_stores, onBrowse)
            when {
                state.storesLoading -> CircularProgressIndicator(Modifier.testTag("market-home-stores-loading"))
                state.storesError != null -> HomeReadFailure(state.storesError, onRetry)
                state.visibleStores.isEmpty() -> Text(stringResource(R.string.home_market_stores_empty))
                else -> HomeMerchantShelf(state.visibleStores, imageBaseUrl,
                    tag = { "market-home-store-${it.id}" }, onStore = onStore, market = true)
            }
        }
    }
    item(key = "market-discovery-products-status") {
        Column(Modifier.fillMaxWidth().padding(horizontal = Design.screenInset),
            verticalArrangement = Arrangement.spacedBy(Design.spacingSmall)) {
            HomeDiscoveryHeading(R.string.home_everyday_essentials, onSearch, R.string.home_market_search_products)
            when {
                state.productsLoading || state.storesLoading -> CircularProgressIndicator(Modifier.testTag("market-home-products-loading"))
                state.productsError != null -> HomeReadFailure(state.productsError, onRetry)
                state.stores == null -> Text(stringResource(R.string.home_market_products_waiting))
                state.visibleProducts.isEmpty() -> Text(stringResource(R.string.home_market_products_empty))
            }
        }
    }
    items(state.visibleProducts, key = { marketProductKey(it.first) }) { (product, merchant) ->
        MarketHomeProduct(product, merchant, imageBaseUrl) { onProduct(product) }
    }
}

@Composable
private fun HomeReadFailure(message: String, onRetry: () -> Unit) {
    Text(message, color = MaterialTheme.colorScheme.error)
    TextButton(onClick = onRetry) { Text(stringResource(R.string.home_discovery_retry)) }
}

@Composable
private fun MarketHomeProduct(product: Product, merchant: Store, imageBaseUrl: String, onOpen: () -> Unit) {
    val offer = product.searchOffer(merchant)
    val defaultVariant = product.variants.singleOrNull { it.isDefault }
    val shown = product.copy(imageUrl = searchPhoto(product.imageUrl, imageBaseUrl))
    ProductCard(shown, imageBaseUrl, onOpen,
        modifier = Modifier.padding(horizontal = Design.screenInset).testTag(marketProductKey(product)),
        compact = true, bazaarilla = true, market = true, summary = {
            Text(merchant.name, style = MaterialTheme.typography.labelMedium)
            if (offer != null) {
                val quantity = defaultVariant?.let { "${it.quantityValue.stripTrailingZeros().toPlainString()} ${it.unitType.shortLabel}" }
                Text(listOfNotNull(offer.quantity, quantity).distinct().joinToString(" · "), style = MaterialTheme.typography.labelMedium)
            }
            HomeOfferActionRow(offer?.price)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Design.spacingSmall),
                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (offer != null) defaultVariant?.let {
                    Text(stringResource(R.string.home_market_stock, it.stock), style = MaterialTheme.typography.labelMedium)
                }
                Text(stringResource(when {
                    merchant.availability == null -> R.string.home_market_store_unknown
                    merchant.availability?.available != true -> R.string.home_market_store_unavailable
                    !product.available || defaultVariant?.canOrder == false -> R.string.discovery_item_unavailable
                    offer == null -> R.string.discovery_ordering_unavailable
                    else -> R.string.discovery_item_available
                }), style = MaterialTheme.typography.labelMedium)
            }
        })
}


/** The whole card owns its single details click. The accent label makes the action visible. */
@Composable
internal fun HomeOfferActionRow(price: String?) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(Design.spacingExtraSmall),
        itemVerticalAlignment = Alignment.CenterVertically) {
        if (price != null) {
            Text(price, style = MaterialTheme.typography.titleLarge.copy(fontSize = Design.priceSize),
                color = MaterialTheme.colorScheme.primary)
        } else {
            Text(stringResource(R.string.home_market_offer_unavailable), style = MaterialTheme.typography.labelMedium)
        }
        val details = stringResource(R.string.discovery_view_details)
        Surface(color = MaterialTheme.colorScheme.primary, shape = Design.controlShape,
            modifier = Modifier.semantics { contentDescription = details }) {
            Text(stringResource(R.string.home_view_product_details),
                Modifier.padding(horizontal = Design.spacingSmall, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}
