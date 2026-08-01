package com.thinking.orderapplication.ui.checkout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.ui.cart.EmptyCartContent
import com.thinking.orderapplication.ui.common.ErrorContent

@Composable
fun CheckoutRoute(
    onBack: () -> Unit,
    onOrderCreated: (Long) -> Unit,
    onManageAddresses: () -> Unit,
    viewModel: CheckoutViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.createdOrder?.id) {
        state.createdOrder?.let { onOrderCreated(it.id) }
    }
    CheckoutScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::loadLatestCart,
        onPlaceOrder = viewModel::placeOrder,
        onSelectAddress = viewModel::selectAddress,
        onManageAddresses = onManageAddresses,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    state: CheckoutUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlaceOrder: () -> Unit,
    onSelectAddress: (Long) -> Unit,
    onManageAddresses: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Checkout") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Cart") }
                },
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            state.loadError != null -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ErrorContent(state.loadError)
                Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) {
                    Text("Retry")
                }
            }
            state.cart == null || state.cart.items.isEmpty() -> EmptyCartContent(
                onBrowseProducts = onBack,
                modifier = Modifier.padding(innerPadding),
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                OrderSummarySection(state.cart)
                Text("Shipping address", modifier = Modifier.padding(top = 20.dp))
                state.addressError?.let { ErrorContent(it) }
                if (state.addresses.isEmpty()) {
                    Text("No saved addresses.")
                } else state.addresses.forEach { address ->
                    TextButton(onClick = { onSelectAddress(address.id) }, enabled = !state.isPlacingOrder) {
                        Text((if (state.selectedAddressId == address.id) "✓ " else "") + "${address.fullName}: ${address.addressLine1}, ${address.city}")
                    }
                }
                Button(onClick = onManageAddresses, enabled = !state.isPlacingOrder, modifier = Modifier.fillMaxWidth()) { Text("Manage addresses") }
                state.submissionError?.let {
                    ErrorContent(it, Modifier.padding(top = 16.dp))
                }
                Button(
                    onClick = onPlaceOrder,
                    enabled = !state.isPlacingOrder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                ) {
                    if (state.isPlacingOrder) {
                        CircularProgressIndicator(strokeWidth = 2.dp)
                    } else {
                        Text("Place order")
                    }
                }
            }
        }
    }
}
