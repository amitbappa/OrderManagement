package com.thinking.orderapplication.ui.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.thinking.orderapplication.domain.model.MarketCheckoutScope
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton
import com.thinking.orderapplication.ui.common.BazaarillaPanel
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme
import com.thinking.orderapplication.core.ui.R

@Composable
fun CartRoute(
    onBackToProducts: () -> Unit,
    onCheckout: () -> Unit,
    viewModel: CartViewModel = hiltViewModel(),
    onBack: (() -> Unit)? = null,
    onMarketCheckout: (MarketCheckoutScope) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshMarketOnResume()
        onPauseOrDispose { }
    }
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
        onMarketCheckout = onMarketCheckout,
    )
}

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
    onMarketCheckout: (MarketCheckoutScope) -> Unit = {},
) = BazaarillaTheme {
    val snackbarHostState = remember { SnackbarHostState() }
    val marketGroups = state.cart?.marketGroups
    val hasOperation = state.updatingItemId != null || state.removingItemId != null || state.isClearingCart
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
            shape = BazaarillaDesign.cardShape,
            containerColor = MaterialTheme.colorScheme.surface,
            text = {
                Column {
                    Text(if (state.cart?.marketGroups != null) "This will remove items from all MARKET stores."
                        else "This will remove all items from your cart.")
                    state.clearCartErrorMessage?.let { message ->
                        ErrorContent(message, Modifier.padding(top = BazaarillaDesign.spacingMedium))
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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BazaarillaScreenHeader(
                title = "Shopping cart",
                reflowTitle = true,
                navigation = {
                    TextButton(
                        onClick = onBack ?: onBackToProducts,
                        modifier = Modifier.heightIn(min = BazaarillaDesign.touchTarget),
                    ) {
                        Text(if (onBack == null) "Products" else stringResource(R.string.back))
                    }
                },
                actions = {
                    val pending = state.pendingMarketCheckout
                    if (pending != null && marketGroups == null) {
                        TextButton(onClick = { onMarketCheckout(pending) }, enabled = !hasOperation) {
                            Text("Resume checkout")
                        }
                    } else if (!state.cart?.items.isNullOrEmpty()) {
                        TextButton(
                            onClick = onRequestClearCart,
                            enabled = !hasOperation,
                            modifier = Modifier.heightIn(min = BazaarillaDesign.touchTarget),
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
            marketGroups != null && (marketGroups.isNotEmpty() || state.pendingMarketCheckout != null) -> MarketCartContent(
                    state = state,
                    hasOperation = hasOperation,
                    onQuantityChange = onQuantityChange,
                    onRemove = onRemove,
                    onCheckout = onMarketCheckout,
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
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(BazaarillaDesign.screenInset),
                    verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingMedium),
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    Modifier.fillMaxWidth().padding(
                        horizontal = BazaarillaDesign.screenInset,
                        vertical = BazaarillaDesign.spacingMedium,
                    ),
                    verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingMedium),
                ) {
                    Text(
                        text = "Cart total: ${state.cart.totalAmount.toPlainString()}",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = BazaarillaDesign.priceSize),
                    )
                    BazaarillaPrimaryButton(
                        onClick = onCheckout,
                        enabled = !hasOperation,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Checkout")
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketCartContent(
    state: CartUiState,
    hasOperation: Boolean,
    onQuantityChange: (Long, Int) -> Unit,
    onRemove: (Long) -> Unit,
    onCheckout: (MarketCheckoutScope) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cart = requireNotNull(state.cart)
    val pending = state.pendingMarketCheckout
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(BazaarillaDesign.screenInset),
        verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingMedium),
    ) {
        item("market-basket-summary") {
            Column(verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingMedium)) {
                val count = cart.items.sumOf { it.quantity }
                Text(if (count == 1) "1 item" else "$count items", style = MaterialTheme.typography.titleMedium)
                if (pending != null) {
                    BazaarillaPrimaryButton(onClick = { onCheckout(pending) }, enabled = !hasOperation) {
                        Text("Resume checkout")
                    }
                }
            }
        }
        items(requireNotNull(cart.marketGroups), key = { it.scope.cartId }) { group ->
            BazaarillaPanel(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(BazaarillaDesign.screenInset),
                    verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingMedium),
                ) {
                    Text(group.storeName, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                    group.cart.items.forEach { line ->
                        CartItemCard(
                            item = line,
                            isUpdating = state.updatingItemId == line.id,
                            isRemoving = state.removingItemId == line.id,
                            controlsEnabled = !hasOperation,
                            onQuantityChange = { onQuantityChange(line.id, it) },
                            onRemove = { onRemove(line.id) },
                        )
                    }
                    Text("Store subtotal: ${group.currency} ${group.cart.totalAmount.toPlainString()}",
                        style = MaterialTheme.typography.titleMedium)
                    Text("Delivery, fees and tax awaiting checkout quote",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium)
                    BazaarillaPrimaryButton(
                        onClick = { onCheckout(group.scope) },
                        enabled = !hasOperation && pending == null,
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Checkout for ${group.storeName}"
                        },
                    ) {
                        Text("Checkout")
                    }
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
        BazaarillaPrimaryButton(
            onClick = onRetry,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text("Retry")
        }
    }
}
