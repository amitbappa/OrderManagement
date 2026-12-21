package com.thinking.orderapplication.ui.store.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.ui.common.*
import com.thinking.orderapplication.ui.product.list.ProductCard
import com.thinking.orderapplication.ui.theme.BazaarillaDesign as Design
import java.util.Currency

// Store.currency alone can contain a legacy fallback. Only a reported code is evidence.
internal fun Store.marketCurrency(): String? {
    val code = reportedCurrency ?: return null
    if (orderChannel != OrderChannel.MARKET || code != currency) return null
    val unit = runCatching { Currency.getInstance(code) }.getOrNull() ?: return null
    return code.takeIf { unit.defaultFractionDigits >= 0 }
}

internal fun Product.marketCurrency(store: Store?): String? {
    if (store == null || store.id != storeId || orderChannel != store.orderChannel) return null
    val code = store.marketCurrency() ?: return null
    if (currency != null && currency != code) return null
    val variant = initialVariant()
    if (variant != null && (variant.productId != id || variants.count { it.id == variant.id } != 1 ||
            variant.currency != null && variant.currency != code)
    ) return null
    return code
}

@Composable
internal fun MarketCatalog(
    state: StoreCatalogUiState,
    imageBaseUrl: String,
    onBack: () -> Unit,
    onProductClick: (Long) -> Unit,
    onCartClick: () -> Unit,
    cartItemCount: Int,
    onCategorySelected: (Long?) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    backLabel: String,
    modifier: Modifier,
    onScroll: ((Long?, CatalogScroll) -> Unit)?,
    onUpdates: (() -> Unit)?,
) {
    val header: @Composable () -> Unit = {
        BazaarillaScreenHeader(
            state.store?.name ?: "Store catalog",
            navigation = { BazaarillaBackAction(backLabel, onBack) },
            reflowTitle = true,
            actions = {
                if (onUpdates != null) BazaarillaUpdatesAction(onUpdates)
                else CartTopBarAction(cartItemCount, onCartClick, bazaarilla = true, inlineBadge = true)
            },
        )
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val scale = LocalDensity.current.fontScale
        val scrollHeader = scale >= 1.6f || maxHeight < 440.dp || (state.store?.name?.length ?: 0) > 40
        val grid = scale < 2f && maxWidth >= Design.screenInset * 2 + 10.dp + 162.dp * scale.coerceAtLeast(1f) * 2
        val ready = !state.isLoading && state.store != null
        val gridState = if (onScroll == null) {
            rememberLazyGridState()
        } else remember(ready, state.selectedCategoryId, grid, scrollHeader) {
            // The initial loading grid has no products. Resolve the stable key only
            // after the catalog and all previously loaded pages have been hydrated.
            val keys = buildList {
                if (scrollHeader) add("header")
                if (state.store != null || state.disclosures.isNotEmpty()) add("merchant")
                if (state.categories.isNotEmpty()) add("filters")
                addAll(state.products.map { "product:${it.id}" })
                if (!state.isLastPage) add("more")
            }
            val index = keys.indexOf(state.scroll.key)
            if (ready && index >= 0) LazyGridState(index, state.scroll.offset) else LazyGridState()
        }
        LaunchedEffect(gridState, ready, state.selectedCategoryId) {
            if (ready && onScroll != null) {
                snapshotFlow {
                    val item = gridState.layoutInfo.visibleItemsInfo
                        .firstOrNull { it.index == gridState.firstVisibleItemIndex }
                    item?.key?.let { CatalogScroll(it as String, gridState.firstVisibleItemScrollOffset) }
                }.collect { scroll ->
                    if (scroll != null) onScroll(state.selectedCategoryId, scroll)
                }
            }
        }
        Column {
            if (!scrollHeader) header()
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (grid) 2 else 1),
                state = gridState,
                modifier = Modifier.fillMaxSize().testTag("market-grid"),
                contentPadding = PaddingValues(Design.screenInset),
                verticalArrangement = Arrangement.spacedBy(Design.spacingMedium),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (scrollHeader) item("header", span = { GridItemSpan(maxLineSpan) }) { header() }
                if (state.store != null || state.disclosures.isNotEmpty()) {
                    item("merchant", span = { GridItemSpan(maxLineSpan) }) { MarketMerchant(state) }
                }
                if (state.categories.isNotEmpty()) item("filters", span = { GridItemSpan(maxLineSpan) }) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Design.spacingSmall)) {
                        MarketFilter("All", state.selectedCategoryId == null) { onCategorySelected(null) }
                        state.categories.forEach { category ->
                            MarketFilter(category.name, state.selectedCategoryId == category.id) { onCategorySelected(category.id) }
                        }
                    }
                }
                when {
                    state.isLoading -> item("loading", span = { GridItemSpan(maxLineSpan) }) { LoadingContent() }
                    state.products.isEmpty() -> item("empty", span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            if (state.errorMessage != null) {
                                ErrorContent(state.errorMessage)
                                BazaarillaPrimaryButton(onRetry) { Text("Retry") }
                            } else EmptyContent("No products are available in this category.")
                        }
                    }
                    else -> {
                        items(state.products, key = { "product:${it.id}" }) { product ->
                            ProductCard(
                                product, imageBaseUrl, { onProductClick(product.id) },
                                bazaarilla = true, market = true, verifiedCurrency = product.marketCurrency(state.store),
                            )
                        }
                        if (!state.isLastPage) item("more", span = { GridItemSpan(maxLineSpan) }) {
                            BazaarillaPrimaryButton(onLoadMore, Modifier.fillMaxWidth(), enabled = !state.isLoadingMore) {
                                if (state.isLoadingMore) CircularProgressIndicator() else Text("Load more")
                            }
                        }
                        state.errorMessage?.let { message ->
                            item("error", span = { GridItemSpan(maxLineSpan) }) { ErrorContent(message) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketFilter(label: String, selected: Boolean, onClick: () -> Unit) {
    BazaarillaFilterChip(label, selected, onClick, leadingIcon = if (selected) {
        { Icon(Icons.Outlined.Check, null, Modifier.size(Design.compactIconSize)) }
    } else null)
}

@Composable
private fun MarketMerchant(state: StoreCatalogUiState) {
    BazaarillaPanel(Modifier.fillMaxWidth(), Design.marketSupportingSurface) {
        Column(Modifier.padding(Design.spacingMedium), verticalArrangement = Arrangement.spacedBy(Design.spacingExtraSmall)) {
            state.store?.let { store ->
                val open = store.availability?.available == true
                Text(store.availability.statusLabel(), style = MaterialTheme.typography.labelLarge,
                    color = if (open) Design.statusSuccess else MaterialTheme.colorScheme.error)
                store.availability?.let { Text(it.scheduleLabel(), style = MaterialTheme.typography.bodyMedium) }
            }
            state.disclosures["legalName"]?.let { Text("Legal supplier: $it", style = MaterialTheme.typography.bodyMedium) }
            state.disclosures["foodRegistration"]?.let { Text("Verified FSSAI: $it", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
