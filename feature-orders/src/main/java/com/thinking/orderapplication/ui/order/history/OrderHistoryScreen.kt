package com.thinking.orderapplication.ui.order.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.ui.common.CustomerChannelIcon
import com.thinking.orderapplication.ui.common.ErrorContent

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
    OrderHistoryScreen(
        state = state,
        onBack = onBack,
        onOrderClick = { viewModel.openOrder(it, onOrderClick) },
        onContinueShopping = onContinueShopping,
        topLevelTitle = topLevelTitle,
        showTopLevelBack = showTopLevelBack,
        customerRootStyle = customerRootStyle,
        onRetry = viewModel::retry,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadNextPage,
        onFilterSelected = viewModel::selectFilter,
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
) {
    Scaffold(
        topBar = {
            TopAppBar(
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
                    if (customerRootStyle) {
                        IconButton(
                            onClick = onRefresh,
                            enabled = !state.isRefreshing && !state.isLoading,
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh orders")
                        }
                    } else {
                        TextButton(
                            onClick = onRefresh,
                            enabled = !state.isRefreshing && !state.isLoading,
                        ) {
                            Text(if (state.isRefreshing) "Refreshing…" else "Refresh")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (customerRootStyle && state.showFilters) {
                OrderFilters(
                    selected = state.filter,
                    onSelected = onFilterSelected,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            when {
                state.isLoading && state.orders.isEmpty() -> Loading(Modifier.weight(1f))
                state.errorMessage != null && state.orders.isEmpty() -> ErrorState(
                    message = state.errorMessage,
                    onRetry = onRetry,
                    modifier = Modifier.weight(1f),
                )
                state.orders.isEmpty() -> EmptyOrderHistoryContent(
                    onContinueShopping = onContinueShopping,
                    modifier = Modifier.weight(1f),
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    state.errorMessage?.let { message ->
                        item { ErrorContent(message) }
                    }
                    items(state.orders, key = { it.id }) { order ->
                        OrderHistoryCard(
                            order = order,
                            onClick = { onOrderClick(order) },
                            customerStyle = customerRootStyle,
                        )
                    }
                    if (!state.isLastPage) {
                        item {
                            Button(
                                onClick = onLoadMore,
                                enabled = !state.isLoadingMore,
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
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ErrorContent(message)
            Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) {
                Text("Retry")
            }
        }
    }
}
