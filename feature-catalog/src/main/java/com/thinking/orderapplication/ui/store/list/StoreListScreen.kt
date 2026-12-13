package com.thinking.orderapplication.ui.store.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.displayLabel
import com.thinking.orderapplication.ui.common.CatalogImage
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.common.statusLabel
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@Composable
fun StoreListRoute(
    imageBaseUrl: String,
    onStoreClick: (Long) -> Unit,
    onLegacyProducts: () -> Unit,
    onCartClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLogout: () -> Unit,
    cartItemCount: Int = 0,
    showLegacyAccountActions: Boolean = true,
    viewModel: StoreListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StoreListScreen(
        state,
        imageBaseUrl,
        onStoreClick,
        viewModel::loadStores,
        onLegacyProducts,
        onCartClick,
        onProfileClick,
        onLogout,
        cartItemCount,
        showLegacyAccountActions,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreListScreen(
    state: StoreListUiState,
    imageBaseUrl: String,
    onStoreClick: (Long) -> Unit,
    onRetry: () -> Unit,
    onLegacyProducts: () -> Unit,
    onCartClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLogout: () -> Unit,
    cartItemCount: Int = 0,
    showLegacyAccountActions: Boolean = true,
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Stores") },
            actions = {
                CartTopBarAction(cartItemCount, onCartClick)
                if (showLegacyAccountActions) {
                    TextButton(onClick = onProfileClick) { Text("Profile") }
                    TextButton(onClick = onLogout) { Text("Logout") }
                }
            },
        )
    }) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.errorMessage != null -> Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                ErrorContent(state.errorMessage)
                Button(onClick = onRetry, Modifier.padding(top = 12.dp)) { Text("Retry") }
                TextButton(onClick = onLegacyProducts) { Text("Browse all products") }
            }
            state.stores.isEmpty() -> Column(
                Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("No stores are available.")
                TextButton(onClick = onLegacyProducts) { Text("Browse all products") }
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.stores, key = Store::id) { store -> StoreCard(store, imageBaseUrl) { onStoreClick(store.id) } }
            }
        }
    }
}

@Composable
fun StoreCard(
    store: Store,
    imageBaseUrl: String,
    availabilityLabel: String? = null,
    photoLed: Boolean = false,
    onClick: () -> Unit,
) {
    val status = availabilityLabel ?: store.availability.statusLabel()
    val preparation = "Preparation: ${store.estimatedPreparationMinutes} min"
    val minimum = "Minimum order: ${store.minimumOrderAmount.toPlainString()}"
    val delivery = "Delivery fee: ${store.deliveryFee.toPlainString()}"
    if (photoLed) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = BazaarillaDesign.cardShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                Modifier.padding(BazaarillaDesign.spacingSmall),
                verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
            ) {
                CatalogImage(
                    store.imageUrl, imageBaseUrl, store.name,
                    Modifier.fillMaxWidth().height(94.dp).clip(BazaarillaDesign.controlShape),
                )
                Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(store.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(store.type.displayLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            status,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (availabilityLabel == null && status == "Open") BazaarillaDesign.statusSuccess
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(preparation, minimum, delivery).forEach {
                            Text(it, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        return
    }
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        CatalogImage(store.imageUrl, imageBaseUrl, store.name, Modifier.fillMaxWidth().height(150.dp))
        Column(Modifier.padding(16.dp)) {
            Text(store.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(store.type.displayLabel, style = MaterialTheme.typography.labelLarge)
            Text(status)
            Text(preparation)
            Text(minimum)
            Text(delivery)
        }
    }
}
