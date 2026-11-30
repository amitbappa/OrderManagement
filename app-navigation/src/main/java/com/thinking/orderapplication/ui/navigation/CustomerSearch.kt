package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.common.CustomerChannelIcon
import com.thinking.orderapplication.ui.common.CustomerChannelLeadingIcon
import com.thinking.orderapplication.ui.common.CustomerSectionHeader
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CustomerSearchFilter { ALL, FOOD, MARKET }

data class CustomerSearchUiState(
    val query: String = "",
    val filter: CustomerSearchFilter = CustomerSearchFilter.ALL,
    val stores: List<Store> = emptyList(),
    val products: List<Product> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val scrollIndex: Int = 0,
    val scrollOffset: Int = 0,
) {
    val visibleStores: List<Store> get() = stores.filter { store ->
        filter.matches(store.orderChannel) && query.matches(store.name, store.description)
    }
    val visibleProducts: List<Product> get() = products.filter { product ->
        filter.matches(product.orderChannel) && query.matches(product.name, product.description, product.storeName)
    }
}

@HiltViewModel
class CustomerSearchViewModel @Inject constructor(
    private val stores: StoreRepository,
    private val products: ProductRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow(CustomerSearchUiState(
        query = savedStateHandle[QUERY_KEY] ?: "",
        filter = savedStateHandle.get<String>(FILTER_KEY)
            ?.let { runCatching { CustomerSearchFilter.valueOf(it) }.getOrNull() }
            ?: CustomerSearchFilter.ALL,
        scrollIndex = savedStateHandle[SCROLL_INDEX_KEY] ?: 0,
        scrollOffset = savedStateHandle[SCROLL_OFFSET_KEY] ?: 0,
    ))
    val state: StateFlow<CustomerSearchUiState> = _state.asStateFlow()

    init { load() }

    fun updateQuery(value: String) {
        if (value.length > 100) return
        savedStateHandle[QUERY_KEY] = value
        _state.update { it.copy(query = value) }
    }

    fun selectFilter(filter: CustomerSearchFilter) {
        savedStateHandle[FILTER_KEY] = filter.name
        _state.update { it.copy(filter = filter) }
    }

    fun rememberScroll(index: Int, offset: Int) {
        savedStateHandle[SCROLL_INDEX_KEY] = index
        savedStateHandle[SCROLL_OFFSET_KEY] = offset
        _state.update { it.copy(scrollIndex = index, scrollOffset = offset) }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            val channels = listOf(OrderChannel.FOOD, OrderChannel.MARKET)
            val storeResults = channels.map { channel -> async { stores.getStores(channel) } }.awaitAll()
            val productResults = channels.map { channel -> async { products.getProducts(channel) } }.awaitAll()
            val loadedStores = storeResults.mapNotNull { result ->
                (result as? ApiResult.Success)?.data
            }.flatten()
            val loadedProducts = productResults.mapNotNull { result ->
                (result as? ApiResult.Success)?.data
            }.flatten()
            val errors = (storeResults + productResults).filterIsInstance<ApiResult.Error>()
            _state.update {
                it.copy(
                    stores = loadedStores.distinctBy { store -> store.orderChannel to store.id },
                    products = loadedProducts.distinctBy { product -> product.orderChannel to product.id },
                    isLoading = false,
                    errorMessage = errors.firstOrNull()?.message.takeIf {
                        loadedStores.isEmpty() && loadedProducts.isEmpty()
                    },
                )
            }
        }
    }

    private companion object {
        const val QUERY_KEY = "customerSearchQuery"
        const val FILTER_KEY = "customerSearchFilter"
        const val SCROLL_INDEX_KEY = "customerSearchScrollIndex"
        const val SCROLL_OFFSET_KEY = "customerSearchScrollOffset"
    }
}

@Composable
fun CustomerSearchRoute(
    cartItemCount: Int,
    onCart: () -> Unit,
    onStore: (Store) -> Unit,
    onProduct: (Product) -> Unit,
    requestedChannel: OrderChannel? = null,
    onSearchRequestConsumed: () -> Unit = {},
    viewModel: CustomerSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(requestedChannel) {
        requestedChannel?.let { channel ->
            viewModel.selectFilter(if (channel == OrderChannel.FOOD) CustomerSearchFilter.FOOD else CustomerSearchFilter.MARKET)
            onSearchRequestConsumed()
        }
    }
    CustomerSearchScreen(
        state = state,
        cartItemCount = cartItemCount,
        onCart = onCart,
        onQuery = viewModel::updateQuery,
        onFilter = viewModel::selectFilter,
        onRetry = viewModel::load,
        onStore = onStore,
        onProduct = onProduct,
        onScroll = viewModel::rememberScroll,
    )
}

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
    onScroll: (Int, Int) -> Unit,
) {
    val listState = rememberLazyListState(state.scrollIndex, state.scrollOffset)
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) -> onScroll(index, offset) }
    }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Search") },
            actions = { CartTopBarAction(cartItemCount, onCart) },
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQuery,
                placeholder = { Text("Search food, grocery, fish…") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null)
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CustomerSearchFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = { onFilter(filter) },
                        label = { Text(filter.name.lowercase().replaceFirstChar(Char::uppercase)) },
                        leadingIcon = {
                            filter.channel?.let { channel ->
                                CustomerChannelIcon(
                                    channel = channel,
                                    contentDescription = "${filter.displayName()} filter",
                                    modifier = Modifier.padding(2.dp),
                                )
                            } ?: Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "All results",
                                modifier = Modifier.padding(2.dp),
                            )
                        },
                    )
                }
            }
            when {
                state.isLoading -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(Modifier.padding(32.dp))
                }
                state.errorMessage != null -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.errorMessage, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(24.dp))
                    TextButton(onClick = onRetry) { Text("Retry") }
                }
                state.visibleStores.isEmpty() && state.visibleProducts.isEmpty() -> Column(
                    Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                ) { Text("No matching stores or products.", modifier = Modifier.padding(24.dp)) }
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (state.visibleStores.isNotEmpty()) item { CustomerSectionHeader("Stores") }
                    items(state.visibleStores.size, key = { "store-${state.visibleStores[it].orderChannel}-${state.visibleStores[it].id}" }) { index ->
                        val store = state.visibleStores[index]
                        SearchResultCard(
                            title = store.name,
                            subtitle = store.description ?: store.type.name.lowercase().replaceFirstChar(Char::uppercase),
                            channel = store.orderChannel,
                            iconDescription = if (store.orderChannel == OrderChannel.FOOD) "Food restaurant" else "Market store",
                        ) { onStore(store) }
                    }
                    if (state.visibleProducts.isNotEmpty()) item { CustomerSectionHeader("Products") }
                    items(state.visibleProducts.size, key = { "product-${state.visibleProducts[it].orderChannel}-${state.visibleProducts[it].id}" }) { index ->
                        val product = state.visibleProducts[index]
                        SearchResultCard(
                            title = product.name,
                            subtitle = product.storeName ?: product.description.orEmpty(),
                            channel = product.orderChannel,
                            iconDescription = if (product.orderChannel == OrderChannel.FOOD) "Food product" else "Market product",
                        ) { onProduct(product) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    title: String,
    subtitle: String,
    channel: OrderChannel,
    iconDescription: String,
    onClick: () -> Unit,
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
                CustomerChannelLeadingIcon(channel, iconDescription)
            },
            headlineContent = {
                Text(title, style = MaterialTheme.typography.titleMedium)
            },
            supportingContent = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (subtitle.isNotBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        channel.name.lowercase().replaceFirstChar(Char::uppercase),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            trailingContent = {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open $title",
                )
            },
        )
    }
}

private val CustomerSearchFilter.channel: OrderChannel? get() = when (this) {
    CustomerSearchFilter.ALL -> null
    CustomerSearchFilter.FOOD -> OrderChannel.FOOD
    CustomerSearchFilter.MARKET -> OrderChannel.MARKET
}

private fun CustomerSearchFilter.displayName(): String = name.lowercase().replaceFirstChar(Char::uppercase)

private fun CustomerSearchFilter.matches(channel: OrderChannel): Boolean = when (this) {
    CustomerSearchFilter.ALL -> channel == OrderChannel.FOOD || channel == OrderChannel.MARKET
    CustomerSearchFilter.FOOD -> channel == OrderChannel.FOOD
    CustomerSearchFilter.MARKET -> channel == OrderChannel.MARKET
}

private fun String.matches(vararg values: String?): Boolean {
    val normalized = trim()
    return normalized.isEmpty() || values.any { it?.contains(normalized, ignoreCase = true) == true }
}
