package com.thinking.orderapplication.ui.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.core.ui.R

@Composable
fun CartRoute(
    onBackToProducts: () -> Unit,
    onCheckout: () -> Unit,
    viewModel: CartViewModel = hiltViewModel(),
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CartScreen(
        state = state,
        onBackToProducts = onBackToProducts,
        onBack = onBack,
        onRetry = viewModel::loadCart,
        onQuantityChange = viewModel::updateQuantity,
        onRemove = viewModel::removeItem,
        onRequestClearCart = viewModel::requestClearCart,
        onConfirmClearCart = viewModel::confirmClearCart,
        onDismissClearCart = viewModel::dismissClearCart,
        onMessageShown = viewModel::clearOperationMessage,
        onCheckout = onCheckout,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    state: CartUiState,
    onBackToProducts: () -> Unit,
    onRetry: () -> Unit,
    onQuantityChange: (Long, Int) -> Unit,
    onRemove: (Long) -> Unit,
    onRequestClearCart: () -> Unit,
    onConfirmClearCart: () -> Unit,
    onDismissClearCart: () -> Unit,
    onMessageShown: () -> Unit,
    onCheckout: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.operationMessage) {
        state.operationMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }
    if (state.isClearConfirmationVisible) {
        AlertDialog(
            onDismissRequest = {
                if (!state.isClearingCart) onDismissClearCart()
            },
            title = { Text("Clear cart?") },
            text = {
                Column {
                    Text("This will remove all items from your cart.")
                    state.clearCartErrorMessage?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissClearCart,
                    enabled = !state.isClearingCart,
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmClearCart,
                    enabled = !state.isClearingCart,
                ) {
                    if (state.isClearingCart) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(4.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(if (state.clearCartErrorMessage == null) "Clear cart" else "Retry")
                    }
                }
            },
        )
    }
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Shopping cart") },
                navigationIcon = {
                    TextButton(onClick = onBack ?: onBackToProducts) {
                        Text(if (onBack == null) "Products" else stringResource(R.string.back))
                    }
                },
                actions = {
                    if (!state.cart?.items.isNullOrEmpty()) {
                        TextButton(
                            onClick = onRequestClearCart,
                            enabled = !state.isClearingCart &&
                                state.updatingItemId == null &&
                                state.removingItemId == null,
                        ) {
                            Text("Clear cart")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            state.errorMessage != null -> CartError(
                message = state.errorMessage,
                onRetry = onRetry,
                modifier = Modifier.padding(innerPadding),
            )
            state.cart == null || state.cart.items.isEmpty() -> EmptyCartContent(
                onBrowseProducts = onBackToProducts,
                modifier = Modifier.padding(innerPadding),
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                val hasOperation =
                    state.updatingItemId != null ||
                        state.removingItemId != null ||
                        state.isClearingCart
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = state.cart.items,
                        key = { it.id },
                    ) { item ->
                        CartItemCard(
                            item = item,
                            isUpdating = state.updatingItemId == item.id,
                            isRemoving = state.removingItemId == item.id,
                            controlsEnabled = !hasOperation,
                            onQuantityChange = { quantity ->
                                onQuantityChange(item.id, quantity)
                            },
                            onRemove = { onRemove(item.id) },
                        )
                    }
                }
                Text(
                    text = "Cart total: ${state.cart.totalAmount.toPlainString()}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                )
                Button(
                    onClick = onCheckout,
                    enabled = !hasOperation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 20.dp),
                ) {
                    Text("Checkout")
                }
            }
        }
    }
}

@Composable
private fun CartError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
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
