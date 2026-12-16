package com.thinking.orderapplication.ui.order.history

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.thinking.orderapplication.ui.common.BazaarillaFilterChip
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.common.BazaarillaSecondaryButton
import com.thinking.orderapplication.ui.common.CustomerChannelIcon
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme
import com.thinking.orderapplication.ui.common.ErrorContent
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

@Composable
fun OrderHistoryRoute(
    onBack: () -> Unit,
    onOrderClick: (com.thinking.orderapplication.domain.model.OrderSummary) -> Unit,
    onContinueShopping: () -> Unit,
    topLevelTitle: String = "Order history",
    showTopLevelBack: Boolean = true,
    customerRootStyle: Boolean = false,
    viewModel: OrderHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val filter = state.filter
    val listState = remember(filter) { LazyListState() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val fontScale = LocalDensity.current.fontScale
    val latestState by rememberUpdatedState(state)
    LaunchedEffect(listState, lifecycle, state.orders.isNotEmpty(), fontScale) {
        if (latestState.orders.isEmpty()) return@LaunchedEffect
        // The exiting entry can still be measured while the shared bottom bar is being removed.
        // Restore and capture the anchor only when this entry owns the settled Orders viewport.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val width = snapshotFlow { listState.layoutInfo.viewportSize.width }.first { it > 0 }
            val current = latestState
            val target = viewModel.scrollAnchor(filter)?.target(current.orders, width, fontScale)
            if (target != null) {
                val (index, offset) = target
                listState.scrollToItem(index + if (current.errorMessage != null) 1 else 0, offset)
            }
            snapshotFlow { listState.historyAnchor(latestState, fontScale) }
                .filterNotNull()
                .collect { viewModel.saveScrollAnchor(filter, it) }
        }
    }
    OrderHistoryScreen(
        state = state,
        onBack = onBack,
        onOrderClick = { viewModel.openOrder(it, filter, listState.historyAnchor(state, fontScale), onOrderClick) },
        onContinueShopping = onContinueShopping,
        topLevelTitle = topLevelTitle,
        showTopLevelBack = showTopLevelBack,
        customerRootStyle = customerRootStyle,
        onRetry = viewModel::retry,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadNextPage,
        onFilterSelected = viewModel::selectFilter,
        listState = listState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderHistoryScreen(
    state: OrderHistoryUiState,
    onBack: () -> Unit,
    onOrderClick: (com.thinking.orderapplication.domain.model.OrderSummary) -> Unit,
    onContinueShopping: () -> Unit,
    topLevelTitle: String = "Order history",
    showTopLevelBack: Boolean = true,
    customerRootStyle: Boolean = false,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onFilterSelected: (OrderFilter) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
) = BazaarillaTheme(enabled = customerRootStyle) {
    Scaffold(
        modifier = if (customerRootStyle) Modifier.focusGroup() else Modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (customerRootStyle) {
                BazaarillaScreenHeader(
                    title = topLevelTitle,
                    navigation = {
                        if (showTopLevelBack) TextButton(onClick = onBack) { Text("Back") }
                    },
                    actions = {
                        IconButton(
                            onClick = onRefresh,
                            enabled = !state.isRequestActive,
                            modifier = Modifier.size(BazaarillaDesign.touchTarget).semantics {
                                contentDescription = "Refresh orders"
                            },
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                        }
                    },
                )
            } else TopAppBar(
                title = {
                    Column {
                        Text(topLevelTitle)
                        if (state.showFilters && !customerRootStyle) {
                            OrderFilters(state.filter, onFilterSelected)
                        }
                    }
                },
                navigationIcon = {
                    if (showTopLevelBack) TextButton(onClick = onBack) { Text("Back") }
                },
                actions = {
                    TextButton(
                        onClick = onRefresh,
                        enabled = !state.isRequestActive,
                    ) {
                        Text(if (state.isRefreshing) "Refreshing…" else "Refresh")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (customerRootStyle && state.showFilters) {
                CustomerOrderFilters(
                    selected = state.filter,
                    onSelected = onFilterSelected,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (customerRootStyle && state.isRefreshing) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            when {
                state.isLoading && state.orders.isEmpty() -> Loading(Modifier.weight(1f))
                state.errorMessage != null && state.orders.isEmpty() -> ErrorState(
                    message = state.errorMessage,
                    onRetry = onRetry,
                    modifier = Modifier.weight(1f),
                    styled = customerRootStyle,
                )
                state.orders.isEmpty() -> EmptyOrderHistoryContent(
                    onContinueShopping = onContinueShopping,
                    modifier = Modifier.weight(1f),
                    styled = customerRootStyle,
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    state.errorMessage?.let { message ->
                        item(key = "history-error") { ErrorContent(message) }
                    }
                    items(state.orders, key = { it.id }) { order ->
                        OrderHistoryCard(
                            order = order,
                            onClick = { onOrderClick(order) },
                            customerStyle = customerRootStyle,
                        )
                    }
                    if (!state.isLastPage) {
                        item(key = "history-load-more") {
                            if (customerRootStyle) {
                                BazaarillaSecondaryButton(onLoadMore, enabled = state.canLoadMore) {
                                    if (state.isLoadingMore) {
                                        CircularProgressIndicator(Modifier.size(BazaarillaDesign.compactIconSize))
                                        Text("Loading more…", Modifier.padding(start = BazaarillaDesign.spacingSmall))
                                    } else {
                                        Text("Load more")
                                    }
                                }
                            } else Button(
                                onClick = onLoadMore,
                                enabled = state.canLoadMore,
                            ) {
                                if (state.isLoadingMore) {
                                    CircularProgressIndicator()
                                } else {
                                    Text("Load more")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerOrderFilters(
    selected: OrderFilter,
    onSelected: (OrderFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
        verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall),
    ) {
        OrderFilter.entries.forEach { filter ->
            BazaarillaFilterChip(
                label = filter.name.lowercase().replaceFirstChar(Char::uppercase),
                selected = selected == filter,
                onClick = { onSelected(filter) },
                leadingIcon = {
                    filter.channel?.let { channel ->
                        CustomerChannelIcon(
                            channel = channel, contentDescription = null,
                            modifier = Modifier.size(BazaarillaDesign.compactIconSize),
                        )
                    } ?: Icon(
                        Icons.AutoMirrored.Filled.List, contentDescription = null,
                        modifier = Modifier.size(BazaarillaDesign.compactIconSize),
                    )
                },
            )
        }
    }
}

@Composable
private fun OrderFilters(
    selected: OrderFilter,
    onSelected: (OrderFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OrderFilter.entries.forEach { filter ->
            FilterChip(
                selected = selected == filter,
                onClick = { onSelected(filter) },
                label = { Text(filter.name.lowercase().replaceFirstChar(Char::uppercase)) },
                leadingIcon = {
                    filter.channel?.let { channel ->
                        CustomerChannelIcon(
                            channel = channel,
                            contentDescription = "${filter.name.lowercase().replaceFirstChar(Char::uppercase)} orders",
                        )
                    } ?: Icon(
                        imageVector = Icons.AutoMirrored.Filled.List,
                        contentDescription = "All orders",
                    )
                },
            )
        }
    }
}

@Composable
private fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    styled: Boolean = false,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ErrorContent(message)
            if (styled) {
                BazaarillaPrimaryButton(onRetry, Modifier.padding(top = BazaarillaDesign.screenInset)) {
                    Text("Retry")
                }
            } else Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) {
                Text("Retry")
            }
        }
    }
}
