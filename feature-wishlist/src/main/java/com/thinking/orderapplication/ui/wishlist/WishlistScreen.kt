package com.thinking.orderapplication.ui.wishlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.thinking.orderapplication.ui.common.ErrorContent

@Composable
fun WishlistRoute(
    onBack: () -> Unit,
    onContinueShopping: () -> Unit,
    onProductClick: (Long, Long?) -> Unit,
    onViewCart: () -> Unit,
    viewModel: WishlistViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WishlistScreen(
        state,
        onBack,
        onContinueShopping,
        onProductClick,
        onViewCart,
        onRetry = { viewModel.loadWishlist() },
        onRefresh = { viewModel.loadWishlist(refresh = true) },
        onRemove = viewModel::removeProduct,
        onAddToCart = viewModel::addToCart,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(
    state: WishlistUiState,
    onBack: () -> Unit,
    onContinueShopping: () -> Unit,
    onProductClick: (Long, Long?) -> Unit,
    onViewCart: () -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onRemove: (Long) -> Unit,
    onAddToCart: (com.thinking.orderapplication.domain.model.WishlistItem) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Wishlist") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back") }
                },
                actions = {
                    TextButton(onClick = onViewCart) { Text("Cart") }
                    TextButton(
                        onClick = onRefresh,
                        enabled = !state.isRefreshing && !state.isLoading,
                    ) {
                        Text(if (state.isRefreshing) "Refreshing…" else "Refresh")
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.isLoading && state.wishlist == null -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            state.errorMessage != null && state.wishlist == null -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ErrorContent(state.errorMessage)
                    Button(onClick = onRetry) { Text("Retry") }
                }
            }
            state.wishlist?.items.isNullOrEmpty() -> EmptyWishlistContent(
                onContinueShopping,
                Modifier.padding(padding),
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.successMessage?.let { message ->
                    item { Text(message) }
                }
                state.errorMessage?.let { message ->
                    item { ErrorContent(message) }
                }
                items(
                    items = state.wishlist?.items.orEmpty(),
                    key = { it.id },
                ) { item ->
                    WishlistItemCard(
                        item = item,
                        isRemoving = state.removingProductId == item.productId,
                        isAddingToCart = state.addingToCartProductId == item.productId,
                        onOpenProduct = { onProductClick(item.productId, item.selectedVariantId) },
                        onRemove = { onRemove(item.productId) },
                        onAddToCart = { onAddToCart(item) },
                    )
                }
            }
        }
    }
}
