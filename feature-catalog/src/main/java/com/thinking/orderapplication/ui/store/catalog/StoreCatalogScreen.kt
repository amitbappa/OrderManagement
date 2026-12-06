package com.thinking.orderapplication.ui.store.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.thinking.orderapplication.ui.common.statusLabel
import com.thinking.orderapplication.ui.common.scheduleLabel
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.product.list.ProductCard

@Composable
fun StoreCatalogRoute(
    imageBaseUrl: String,
    onBack: () -> Unit,
    onProductClick: (Long) -> Unit,
    onCartClick: () -> Unit,
    cartItemCount: Int = 0,
    viewModel: StoreCatalogViewModel = hiltViewModel(),
    backLabel: String = "Stores",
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
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(state.store?.name ?: "Store catalog") },
            navigationIcon = { TextButton(onClick = onBack) { Text(backLabel) } },
            actions = { CartTopBarAction(cartItemCount, onCartClick) },
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            state.store?.let { store ->
                val availability = store.availability
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        availability.statusLabel(),
                        color = if (availability?.available == true) androidx.compose.material3.MaterialTheme.colorScheme.primary
                        else androidx.compose.material3.MaterialTheme.colorScheme.error,
                    )
                    availability?.let { Text(it.scheduleLabel()) }
                }
            }
            state.disclosures["legalName"]?.let { Text("Legal supplier: ${it}", Modifier.padding(horizontal = 16.dp)) }
            state.disclosures["foodRegistration"]?.let { Text("Verified FSSAI: ${it}", Modifier.padding(horizontal = 16.dp)) }
            if (state.categories.isNotEmpty()) CategoryRow(
                state.categories, state.selectedCategoryId, onCategorySelected,
            )
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.errorMessage != null && state.products.isEmpty() -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    ErrorContent(state.errorMessage)
                    Button(onClick = onRetry, Modifier.padding(top = 12.dp)) { Text("Retry") }
                }
                state.products.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No products are available in this category.")
                }
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.products, key = { it.id }) { product ->
                        ProductCard(product = product, imageBaseUrl = imageBaseUrl, onClick = { onProductClick(product.id) })
                    }
                    if (!state.isLastPage) item {
                        Button(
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
private fun CategoryRow(
    categories: List<Category>,
    selectedId: Long?,
    onSelected: (Long?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { FilterChip(selected = selectedId == null, onClick = { onSelected(null) }, label = { Text("All") }) }
        items(categories, key = Category::id) { category ->
            FilterChip(
                selected = selectedId == category.id,
                onClick = { onSelected(category.id) },
                label = { Text(category.name) },
            )
        }
    }
}
