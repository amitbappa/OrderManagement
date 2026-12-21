package com.thinking.orderapplication.ui.product.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.common.BazaarillaUpdatesAction
import com.thinking.orderapplication.ui.theme.BazaarillaTheme

@Composable
fun ProductListRoute(
    imageBaseUrl: String,
    onProductClick: (Long) -> Unit,
    onCartClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onWishlistClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLogout: () -> Unit,
    cartItemCount: Int = 0,
    showLegacyAccountActions: Boolean = true,
    onUpdates: (() -> Unit)? = null,
    viewModel: ProductListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProductListScreen(
        state = state,
        imageBaseUrl = imageBaseUrl,
        onProductClick = onProductClick,
        onRetry = viewModel::loadProducts,
        onLogout = onLogout,
        onCartClick = onCartClick,
        onOrdersClick = onOrdersClick,
        onWishlistClick = onWishlistClick,
        onProfileClick = onProfileClick,
        cartItemCount = cartItemCount,
        showLegacyAccountActions = showLegacyAccountActions,
        onUpdates = onUpdates,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductListScreen(
    state: ProductListUiState,
    imageBaseUrl: String,
    onProductClick: (Long) -> Unit,
    onRetry: () -> Unit,
    onLogout: () -> Unit,
    onCartClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onWishlistClick: () -> Unit,
    onProfileClick: () -> Unit,
    cartItemCount: Int = 0,
    showLegacyAccountActions: Boolean = true,
    modifier: Modifier = Modifier,
    onUpdates: (() -> Unit)? = null,
) = BazaarillaTheme(enabled = onUpdates != null) {
    val content: @Composable (PaddingValues) -> Unit = { innerPadding ->
        when {
            state.isLoading -> ProductLoading(Modifier.padding(innerPadding))
            state.errorMessage != null -> ProductError(
                message = state.errorMessage,
                onRetry = onRetry,
                modifier = Modifier.padding(innerPadding),
            )
            state.products.isEmpty() -> ProductEmpty(Modifier.padding(innerPadding))
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = state.products,
                    key = { it.id },
                ) { product ->
                    ProductCard(
                        product = product,
                        imageBaseUrl = imageBaseUrl,
                        onClick = { onProductClick(product.id) },
                        combinedFallback = onUpdates != null,
                    )
                }
            }
        }
    }
    if (onUpdates != null) {
        Column(modifier.fillMaxSize()) {
            BazaarillaScreenHeader("Products", reflowTitle = true, titleReflowWidth = 200.dp,
                windowInsets = WindowInsets(0)) { BazaarillaUpdatesAction(onUpdates) }
            Box(Modifier.weight(1f)) { content(PaddingValues(0.dp)) }
        }
    } else {
        Scaffold(modifier = modifier, topBar = {
            TopAppBar(title = { Text("Products") }, actions = {
                CartTopBarAction(cartItemCount, onCartClick)
                if (showLegacyAccountActions) {
                    TextButton(onClick = onProfileClick) { Text("Profile") }
                    TextButton(onClick = onWishlistClick) { Text("Wishlist") }
                    TextButton(onClick = onOrdersClick) { Text("Orders") }
                    TextButton(onClick = onLogout) { Text("Logout") }
                }
            })
        }, content = content)
    }
}

@Composable
private fun ProductLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ProductEmpty(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text("No products are available.")
    }
}

@Composable
private fun ProductError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ErrorContent(message)
        Button(
            onClick = onRetry,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text("Retry")
        }
    }
}
