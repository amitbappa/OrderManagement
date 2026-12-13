package com.thinking.orderapplication.ui.wishlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.common.CustomerChannelIcon
import com.thinking.orderapplication.ui.common.ErrorContent

@Composable
fun WishlistRoute(
    onBack: () -> Unit,
    onContinueShopping: () -> Unit,
    onProductClick: (com.thinking.orderapplication.domain.model.WishlistItem) -> Unit,
    onViewCart: (com.thinking.orderapplication.config.OrderChannel?) -> Unit,
    cartItemCount: Int = 0,
    viewModel: WishlistViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WishlistScreen(
        state,
        onBack,
        onContinueShopping,
        onProductClick,
        onViewCart,
        cartItemCount,
        onRetry = { viewModel.loadWishlist() },
        onRefresh = { viewModel.loadWishlist(refresh = true) },
        onRemove = viewModel::removeProduct,
        onAddToCart = viewModel::addToCart,
        onFilterSelected = viewModel::selectFilter,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(
    state: WishlistUiState,
    onBack: () -> Unit,
    onContinueShopping: () -> Unit,
    onProductClick: (com.thinking.orderapplication.domain.model.WishlistItem) -> Unit,
    onViewCart: (com.thinking.orderapplication.config.OrderChannel?) -> Unit,
    cartItemCount: Int = 0,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onRemove: (com.thinking.orderapplication.domain.model.WishlistItem) -> Unit,
    onAddToCart: (com.thinking.orderapplication.domain.model.WishlistItem) -> Unit,
    onFilterSelected: (WishlistFilter) -> Unit = {},
) {
    val hasCachedItems = !state.wishlist?.items.isNullOrEmpty()
    val blockingError = state.loadErrorMessage ?: state.errorMessage
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Wishlist") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    CartTopBarAction(
                        itemCount = cartItemCount,
                        onClick = { onViewCart(state.filter.channel) },
                    )
                    IconButton(
                        onClick = onRefresh,
                        enabled = !state.isRefreshing && !state.isLoading,
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh wishlist")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.showFilters) {
                WishlistFilters(
                    selected = state.filter,
                    onSelected = onFilterSelected,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (hasCachedItems) {
                state.loadErrorMessage?.let { message ->
                    ErrorContent(
                        "$message Showing previously loaded wishlist items.",
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                when {
                    (state.isLoading || state.isRefreshing) && !hasCachedItems -> Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }
                    blockingError != null && !hasCachedItems -> Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ErrorContent(blockingError)
                            Button(onClick = onRetry) { Text("Retry") }
                        }
                    }
                    state.wishlist?.items?.isEmpty() == true -> EmptyWishlistContent(onContinueShopping)
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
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
                            key = { "${it.orderChannel.name}:${it.id}" },
                        ) { item ->
                            WishlistItemCard(
                                item = item,
                                isRemoving = state.removingItem == (item.orderChannel to item.productId),
                                isAddingToCart = state.addingToCartItem == (item.orderChannel to item.productId),
                                onOpenProduct = { onProductClick(item) },
                                onRemove = { onRemove(item) },
                                onAddToCart = { onAddToCart(item) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WishlistFilters(
    selected: WishlistFilter,
    onSelected: (WishlistFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WishlistFilter.entries.forEach { filter ->
            FilterChip(
                selected = selected == filter,
                onClick = { onSelected(filter) },
                label = {
                    Text(
                        text = filter.name.lowercase().replaceFirstChar(Char::uppercase),
                        maxLines = 1,
                    )
                },
                leadingIcon = filter.channel?.let { channel ->
                    {
                        CustomerChannelIcon(
                            channel = channel,
                            contentDescription = "${filter.name.lowercase().replaceFirstChar(Char::uppercase)} wishlist filter",
                        )
                    }
                },
            )
        }
    }
}
