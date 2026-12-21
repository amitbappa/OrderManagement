package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.common.BazaarillaUpdatesAction
import com.thinking.orderapplication.ui.common.CatalogImage
import com.thinking.orderapplication.ui.common.CustomerChannelIcon
import com.thinking.orderapplication.ui.theme.BazaarillaDesign as Design
import com.thinking.orderapplication.ui.theme.BazaarillaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerSearchScreen(
    state: CustomerSearchUiState,
    cartItemCount: Int,
    onCart: () -> Unit,
    onQuery: (String) -> Unit,
    onFilter: (CustomerSearchFilter) -> Unit,
    onRetry: () -> Unit,
    onStore: (Store) -> Unit,
    onProduct: (Product) -> Unit,
    onScroll: (Int, Int, String?) -> Unit,
    imageBaseUrl: String = "",
    onUpdates: (() -> Unit)? = null,
) = BazaarillaTheme {
    // The outer CustomerScaffold already handles the system bars. Compose the
    // header first so sequential focus follows the visual order into Search.
    Column(Modifier.fillMaxSize().background(Design.background)) {
        if (onUpdates != null) {
            BazaarillaScreenHeader("Search", reflowTitle = true, titleReflowWidth = 180.dp,
                windowInsets = WindowInsets(0)) { BazaarillaUpdatesAction(onUpdates) }
        } else TopAppBar(
            title = { Text("Search", style = MaterialTheme.typography.headlineSmall) },
            actions = {
                CartTopBarAction(
                    cartItemCount, onCart, Modifier.padding(end = Design.spacingSmall),
                    inlineBadge = LocalDensity.current.fontScale > 1f || cartItemCount >= 10,
                )
            },
            windowInsets = WindowInsets(0),
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Design.background),
        )
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val scale = LocalDensity.current.fontScale
            val twoColumns = state.filter == CustomerSearchFilter.MARKET && scale < 2f &&
                maxWidth >= Design.screenInset * 2 + 10.dp + 162.dp * scale.coerceAtLeast(1f) * 2
            val scrollControls = scale >= 1.6f || maxHeight < 320.dp
            val results = remember(state.query, state.filter, state.stores, state.products) { state.results() }
            val ready = !state.isLoading && state.errorMessage == null && results.isNotEmpty()
            // Wait for catalog hydration before resolving the saved anchor. An index
            // alone can point to a different merchant after a reload or grid reflow.
            val grid = remember(ready, twoColumns, scrollControls) {
                val position = results.indexOfFirst { it.key == state.scrollKey }
                val index = when {
                    position >= 0 -> position + (if (scrollControls) 1 else 0)
                    state.scrollKey == "controls" -> 0
                    else -> state.scrollIndex
                }
                if (ready) LazyGridState(index, state.scrollOffset) else LazyGridState()
            }
            LaunchedEffect(grid) {
                if (ready) snapshotFlow {
                    val index = grid.firstVisibleItemIndex
                    val key = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.key as? String
                    Triple(index, grid.firstVisibleItemScrollOffset, key)
                }.collect { (index, offset, key) ->
                    if (key != null) onScroll(index, offset, key)
                }
            }
            Column {
                if (!scrollControls) SearchControls(state, onQuery, onFilter)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (twoColumns) 2 else 1),
                    state = grid,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Design.screenInset, vertical = Design.spacingMedium),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (scrollControls) item(key = "controls", span = { GridItemSpan(maxLineSpan) }) {
                        SearchControls(state, onQuery, onFilter, inset = false)
                    }
                    if (!ready) item(span = { GridItemSpan(maxLineSpan) }) {
                        SearchFeedback(state, onRetry)
                    } else items(
                        results, key = { it.key },
                        span = { GridItemSpan(if (it is SearchResult.Item) 1 else maxLineSpan) },
                    ) { result ->
                        when (result) {
                            is SearchResult.Heading -> Text(result.text, style = MaterialTheme.typography.titleLarge)
                            is SearchResult.Merchant -> with(result.store) {
                                SearchCard(
                                    name, description ?: type.name.lowercase().replaceFirstChar(Char::uppercase),
                                    orderChannel, when {
                                        orderChannel == OrderChannel.FOOD -> "Restaurant"
                                        type == StoreType.GROCERY -> "Grocery store"
                                        else -> "Store"
                                    }, stacked = scale >= 1.6f,
                                ) { onStore(this) }
                            }
                            is SearchResult.Item -> with(result.product) {
                                SearchCard(
                                    name, storeName ?: description.orEmpty(), orderChannel,
                                    if (orderChannel == OrderChannel.FOOD) "Dish" else "Product",
                                    stacked = twoColumns || scale >= 1.6f,
                                    offer = result.offer, photo = searchPhoto(imageUrl, imageBaseUrl),
                                ) { onProduct(this) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchFeedback(state: CustomerSearchUiState, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            state.isLoading -> CircularProgressIndicator()
            state.errorMessage != null -> {
                Text(state.errorMessage, color = Design.statusError)
                TextButton(onClick = onRetry) { Text("Retry") }
            }
            else -> Text("No matching stores or products.")
        }
    }
}

@Composable
private fun SearchControls(
    state: CustomerSearchUiState,
    onQuery: (String) -> Unit,
    onFilter: (CustomerSearchFilter) -> Unit,
    inset: Boolean = true,
) {
    val hint = when (state.filter) {
        CustomerSearchFilter.ALL -> "Search food and market"
        CustomerSearchFilter.FOOD -> "Search restaurants and dishes"
        CustomerSearchFilter.MARKET -> "Search stores and products"
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = if (inset) Design.screenInset else 0.dp),
        verticalArrangement = Arrangement.spacedBy(Design.spacingSmall),
    ) {
        OutlinedTextField(
            value = state.query, onValueChange = onQuery, singleLine = true,
            placeholder = { Text(hint) },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            shape = Design.cardShape,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CustomerSearchFilter.entries.forEach { filter ->
                val selected = state.filter == filter
                val label = filter.displayName()
                val description = if (filter.channel == null) "All results" else "$label filter"
                FilterChip(
                    selected = selected, onClick = { onFilter(filter) },
                    modifier = Modifier.heightIn(min = Design.touchTarget),
                    shape = MaterialTheme.shapes.extraLarge,
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Design.cardSurface,
                        selectedContainerColor = Design.primaryAction,
                        selectedLabelColor = Design.cardSurface,
                        selectedLeadingIconColor = Design.cardSurface,
                    ),
                    leadingIcon = {
                        val channel = filter.channel
                        val icon = Modifier.size(Design.compactIconSize)
                        when {
                            selected -> Icon(Icons.Filled.Check, description, icon)
                            channel != null -> CustomerChannelIcon(channel, description, icon)
                            else -> Icon(Icons.Filled.Search, description, icon)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SearchCard(
    title: String,
    subtitle: String,
    channel: OrderChannel,
    kind: String,
    stacked: Boolean,
    offer: SearchOffer? = null,
    photo: String? = null,
    onClick: () -> Unit,
) {
    val food = channel == OrderChannel.FOOD
    val accent = if (food) Design.primaryAction else Design.statusSuccess
    val tint = if (food) Design.selectedSurface else Design.marketSupportingSurface
    val channelName = if (food) "Food" else "Market"
    val thumbnail: @Composable () -> Unit = {
        val size = when {
            stacked -> Modifier.fillMaxWidth().height(80.dp)
            photo != null -> Modifier.size(76.dp)
            else -> Modifier.size(Design.touchTarget)
        }
        Box(size.clip(Design.controlShape).background(tint), contentAlignment = Alignment.Center) {
            if (photo != null) CatalogImage(photo, "", title, Modifier.fillMaxSize())
            else CustomerChannelIcon(channel, "$channelName ${kind.lowercase()}", tint = accent)
        }
    }
    val details: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Design.spacingExtraSmall)) {
            Text("$channelName · $kind", style = MaterialTheme.typography.labelMedium, color = accent)
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Design.secondaryText)
            offer?.let {
                Text(it.quantity, style = MaterialTheme.typography.bodyMedium, color = Design.secondaryText)
                Text(it.price, style = MaterialTheme.typography.titleLarge.copy(fontSize = Design.priceSize), color = Design.primaryAction)
            }
        }
    }
    Card(
        onClick = onClick, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Design.cardSurface, contentColor = Design.primaryText),
        shape = Design.cardShape, border = BorderStroke(1.dp, Design.border),
    ) {
        if (stacked) {
            Column(Modifier.padding(Design.spacingMedium), verticalArrangement = Arrangement.spacedBy(Design.spacingSmall)) {
                thumbnail()
                details(Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.padding(Design.spacingMedium), horizontalArrangement = Arrangement.spacedBy(Design.spacingSmall)) {
                thumbnail()
                details(Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Design.secondaryText)
            }
        }
    }
}
