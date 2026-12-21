package com.thinking.orderapplication.ui.store.list

import com.thinking.orderapplication.domain.model.catalogPrice
import com.thinking.orderapplication.ui.store.catalog.marketCurrency
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.displayLabel
import com.thinking.orderapplication.ui.common.CatalogImage
import com.thinking.orderapplication.ui.common.BazaarillaOutlinedAction
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.common.BazaarillaUpdatesAction
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.common.statusLabel
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.common.LoadingContent
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme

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
    bazaarilla: Boolean = false,
    modifier: Modifier = Modifier,
    market: Boolean = false,
    onUpdates: (() -> Unit)? = null,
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
        bazaarilla,
        modifier,
        market = market,
        onUpdates = onUpdates,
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
    bazaarilla: Boolean = false,
    modifier: Modifier = Modifier,
    market: Boolean = false,
    onUpdates: (() -> Unit)? = null,
) = BazaarillaTheme(enabled = bazaarilla) {
    Scaffold(modifier = modifier, topBar = {
        val actions: @Composable RowScope.() -> Unit = {
            if (bazaarilla && onUpdates != null) {
                BazaarillaUpdatesAction(onUpdates)
            } else {
                CartTopBarAction(cartItemCount, onCartClick, bazaarilla = bazaarilla, inlineBadge = market)
            }
            if (showLegacyAccountActions) {
                TextButton(onClick = onProfileClick) { Text("Profile") }
                TextButton(onClick = onLogout) { Text("Logout") }
            }
        }
        if (bazaarilla) BazaarillaScreenHeader("Stores", reflowTitle = market || onUpdates != null, actions = actions)
        else TopAppBar(title = { Text("Stores") }, actions = actions)
    }) { padding ->
        when {
            state.isLoading -> LoadingContent(Modifier.padding(padding))
            state.errorMessage != null -> Column(
                Modifier.fillMaxSize().padding(padding).then(if (market) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                ErrorContent(state.errorMessage)
                if (bazaarilla) BazaarillaPrimaryButton(onRetry, Modifier.padding(top = BazaarillaDesign.spacingMedium)) { Text("Retry") }
                else Button(onClick = onRetry, Modifier.padding(top = 12.dp)) { Text("Retry") }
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
                items(state.stores, key = Store::id) { store ->
                    StoreCard(store, imageBaseUrl, photoLed = bazaarilla, market = market, photoHeight = 144.dp) { onStoreClick(store.id) }
                }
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
    photoHeight: Dp = 94.dp,
    market: Boolean = false,
    homeCompact: Boolean = false,
    onClick: () -> Unit,
) {
    val status = availabilityLabel ?: store.availability.statusLabel()
    val denomination = if (market) store.marketCurrency() else if (homeCompact) {
        store.reportedCurrency?.takeIf { it == store.currency }
    } else null
    val metrics = listOf(
        "Preparation" to "${store.estimatedPreparationMinutes} min",
        "Minimum order" to store.minimumOrderAmount.catalogPrice(denomination),
        "Delivery fee" to store.deliveryFee.catalogPrice(denomination),
    )
    if (photoLed) {
        BazaarillaOutlinedAction(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = BazaarillaDesign.cardShape,
        ) {
            Column(
                Modifier.padding(if (homeCompact) BazaarillaDesign.spacingExtraSmall else BazaarillaDesign.spacingSmall),
                verticalArrangement = Arrangement.spacedBy(if (homeCompact) BazaarillaDesign.spacingExtraSmall else BazaarillaDesign.spacingSmall),
            ) {
                CatalogImage(
                    store.imageUrl, imageBaseUrl, store.name,
                    Modifier.fillMaxWidth().height(photoHeight).clip(BazaarillaDesign.controlShape),
                )
                Column(
                    Modifier.padding(horizontal = BazaarillaDesign.spacingExtraSmall, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(if (homeCompact) 2.dp else BazaarillaDesign.spacingExtraSmall),
                ) {
                    Text(store.name, style = if (homeCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall)) {
                        Text(store.type.displayLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val open = availabilityLabel == null && status == "Open"
                        val statusColor = if (open) BazaarillaDesign.statusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (open) Icon(Icons.Outlined.Check, contentDescription = null, Modifier.size(14.dp), tint = statusColor)
                            Text(status, style = MaterialTheme.typography.labelMedium, color = statusColor)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
                        verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall),
                    ) {
                        val valueStyle = SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        metrics.forEach { (label, value) ->
                            Text(
                                buildAnnotatedString {
                                    append(label)
                                    append(": ")
                                    withStyle(valueStyle) { append(value) }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
            metrics.forEach { (label, value) -> Text("$label: $value") }
        }
    }
}
