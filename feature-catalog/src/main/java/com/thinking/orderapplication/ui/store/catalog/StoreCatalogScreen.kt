package com.thinking.orderapplication.ui.store.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.ui.common.BazaarillaBackAction
import com.thinking.orderapplication.ui.common.BazaarillaFilterChip
import com.thinking.orderapplication.ui.common.BazaarillaPanel
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.common.statusLabel
import com.thinking.orderapplication.ui.common.scheduleLabel
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.common.BazaarillaUpdatesAction
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.common.EmptyContent
import com.thinking.orderapplication.ui.common.LoadingContent
import com.thinking.orderapplication.ui.product.list.ProductCard
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme

@Composable
fun StoreCatalogRoute(
    imageBaseUrl: String,
    onBack: () -> Unit,
    onProductClick: (Long) -> Unit,
    onCartClick: () -> Unit,
    cartItemCount: Int = 0,
    viewModel: StoreCatalogViewModel = hiltViewModel(),
    backLabel: String = "Stores",
    bazaarilla: Boolean = false,
    modifier: Modifier = Modifier,
    market: Boolean = false,
    onUpdates: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StoreCatalogScreen(
        state = state,
        imageBaseUrl = imageBaseUrl,
        onBack = onBack,
        onProductClick = onProductClick,
        onCartClick = onCartClick,
        cartItemCount = cartItemCount,
        onCategorySelected = viewModel::selectCategory,
        onRetry = viewModel::loadCatalog,
        onLoadMore = viewModel::loadMore,
        backLabel = backLabel,
        bazaarilla = bazaarilla,
        modifier = modifier,
        market = market,
        onUpdates = onUpdates,
        onScroll = viewModel::rememberScroll,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreCatalogScreen(
    state: StoreCatalogUiState,
    imageBaseUrl: String,
    onBack: () -> Unit,
    onProductClick: (Long) -> Unit,
    onCartClick: () -> Unit,
    cartItemCount: Int = 0,
    onCategorySelected: (Long?) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    backLabel: String = "Stores",
    bazaarilla: Boolean = false,
    modifier: Modifier = Modifier,
    market: Boolean = false,
    onUpdates: (() -> Unit)? = null,
    onScroll: ((Long?, CatalogScroll) -> Unit)? = null,
) = BazaarillaTheme(enabled = bazaarilla) {
    if (market) {
        MarketCatalog(state, imageBaseUrl, onBack, onProductClick, onCartClick, cartItemCount,
            onCategorySelected, onRetry, onLoadMore, backLabel, modifier, onScroll, onUpdates)
        return@BazaarillaTheme
    }
    Scaffold(modifier = modifier, topBar = {
        val title = state.store?.name ?: "Store catalog"
        if (bazaarilla) BazaarillaScreenHeader(
            title = title,
            reflowTitle = onUpdates != null,
            navigation = { BazaarillaBackAction(backLabel, onBack) },
            actions = {
                if (onUpdates != null) BazaarillaUpdatesAction(onUpdates)
                else CartTopBarAction(cartItemCount, onCartClick, bazaarilla = true)
            },
        ) else TopAppBar(
            title = { Text(title) },
            navigationIcon = { TextButton(onClick = onBack) { Text(backLabel) } },
            actions = { CartTopBarAction(cartItemCount, onCartClick) },
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (bazaarilla) {
                BazaarillaMerchantInformation(state)
            } else {
                state.store?.let { store ->
                    val availability = store.availability
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(availability.statusLabel(), color = if (availability?.available == true) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error)
                        availability?.let { Text(it.scheduleLabel()) }
                    }
                }
                state.disclosures["legalName"]?.let { Text("Legal supplier: ${it}", Modifier.padding(horizontal = 16.dp)) }
                state.disclosures["foodRegistration"]?.let { Text("Verified FSSAI: ${it}", Modifier.padding(horizontal = 16.dp)) }
            }
            if (state.categories.isNotEmpty()) CategoryRow(
                state.categories, state.selectedCategoryId, onCategorySelected, bazaarilla,
            )
            when {
                state.isLoading -> LoadingContent()
                state.errorMessage != null && state.products.isEmpty() -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    ErrorContent(state.errorMessage)
                    if (bazaarilla) BazaarillaPrimaryButton(onRetry, Modifier.padding(top = BazaarillaDesign.spacingMedium)) { Text("Retry") }
                    else Button(onClick = onRetry, Modifier.padding(top = 12.dp)) { Text("Retry") }
                }
                state.products.isEmpty() -> EmptyContent("No products are available in this category.")
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.products, key = { it.id }) { product ->
                        ProductCard(product = product, imageBaseUrl = imageBaseUrl,
                            onClick = { onProductClick(product.id) }, bazaarilla = bazaarilla)
                    }
                    if (!state.isLastPage) item {
                        if (bazaarilla) BazaarillaPrimaryButton(
                            onClick = onLoadMore, modifier = Modifier.fillMaxWidth(), enabled = !state.isLoadingMore,
                        ) {
                            if (state.isLoadingMore) CircularProgressIndicator() else Text("Load more")
                        } else Button(
                            onClick = onLoadMore,
                            enabled = !state.isLoadingMore,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.isLoadingMore) CircularProgressIndicator() else Text("Load more")
                        }
                    }
                    state.errorMessage?.let { item { ErrorContent(it) } }
                }
            }
        }
    }
}

@Composable
private fun BazaarillaMerchantInformation(state: StoreCatalogUiState) {
    val legalName = state.disclosures["legalName"]
    val foodRegistration = state.disclosures["foodRegistration"]
    if (state.store == null && legalName == null && foodRegistration == null) return
    Column(
        Modifier.fillMaxWidth().padding(
            horizontal = BazaarillaDesign.screenInset, vertical = BazaarillaDesign.spacingSmall,
        ),
        verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingMedium),
    ) {
        state.store?.let { store ->
            val available = store.availability?.available == true
            val statusColor = if (available) BazaarillaDesign.statusSuccess else MaterialTheme.colorScheme.error
            BazaarillaPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(BazaarillaDesign.spacingMedium), verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall), verticalAlignment = Alignment.CenterVertically) {
                        if (available) Icon(Icons.Outlined.Check, contentDescription = null, Modifier.size(16.dp), tint = statusColor)
                        Text(store.availability.statusLabel(), color = statusColor, style = MaterialTheme.typography.labelLarge)
                    }
                    store.availability?.let { Text(it.scheduleLabel(), style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        if (legalName != null || foodRegistration != null) BazaarillaPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(BazaarillaDesign.spacingMedium), verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall)) {
                legalName?.let { Text("Legal supplier: $it", style = MaterialTheme.typography.bodyMedium) }
                foodRegistration?.let { Text("Verified FSSAI: $it", style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

@Composable
private fun CategoryRow(
    categories: List<Category>,
    selectedId: Long?,
    onSelected: (Long?) -> Unit,
    bazaarilla: Boolean,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { MenuFilter("All", selectedId == null, bazaarilla) { onSelected(null) } }
        items(categories, key = Category::id) { category ->
            MenuFilter(category.name, selectedId == category.id, bazaarilla) { onSelected(category.id) }
        }
    }
}

@Composable
private fun MenuFilter(label: String, selected: Boolean, bazaarilla: Boolean, onClick: () -> Unit) {
    if (bazaarilla) BazaarillaFilterChip(label, selected, onClick)
    else FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}
