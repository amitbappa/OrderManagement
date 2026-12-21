package com.thinking.orderapplication.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
    val scrollKey: String? = null,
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
        scrollKey = savedStateHandle[SCROLL_KEY],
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

    fun rememberScroll(index: Int, offset: Int, key: String? = null) {
        savedStateHandle[SCROLL_KEY] = key
        savedStateHandle[SCROLL_INDEX_KEY] = index
        savedStateHandle[SCROLL_OFFSET_KEY] = offset
        _state.update { it.copy(scrollIndex = index, scrollOffset = offset, scrollKey = key) }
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
        const val SCROLL_KEY = "customerSearchScrollKey"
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
    imageBaseUrl: String = "",
    requestedChannel: OrderChannel? = null,
    onSearchRequestConsumed: () -> Unit = {},
    onUpdates: (() -> Unit)? = null,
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
        onUpdates = onUpdates,
        onQuery = viewModel::updateQuery,
        onFilter = viewModel::selectFilter,
        onRetry = viewModel::load,
        onStore = onStore,
        onProduct = onProduct,
        imageBaseUrl = imageBaseUrl,
        onScroll = viewModel::rememberScroll,
    )
}

internal val CustomerSearchFilter.channel: OrderChannel? get() = when (this) {
    CustomerSearchFilter.ALL -> null
    CustomerSearchFilter.FOOD -> OrderChannel.FOOD
    CustomerSearchFilter.MARKET -> OrderChannel.MARKET
}

internal fun CustomerSearchFilter.displayName(): String = name.lowercase().replaceFirstChar(Char::uppercase)

private fun CustomerSearchFilter.matches(channel: OrderChannel): Boolean = when (this) {
    CustomerSearchFilter.ALL -> channel == OrderChannel.FOOD || channel == OrderChannel.MARKET
    CustomerSearchFilter.FOOD -> channel == OrderChannel.FOOD
    CustomerSearchFilter.MARKET -> channel == OrderChannel.MARKET
}

private fun String.matches(vararg values: String?): Boolean {
    val normalized = trim()
    return normalized.isEmpty() || values.any { it?.contains(normalized, ignoreCase = true) == true }
}
