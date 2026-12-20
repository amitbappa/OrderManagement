package com.thinking.orderapplication.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.StoreRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal const val MARKET_HOME_SHELF_LIMIT = 6

internal data class MarketHomeDiscoveryState(
    val stores: List<Store>? = null,
    val products: List<Product>? = null,
    val storesLoading: Boolean = true,
    val productsLoading: Boolean = true,
    val storesError: String? = null,
    val productsError: String? = null,
) {
    val ready: Boolean get() = stores != null && products != null
    val visibleStores: List<Store> get() = stores.orEmpty().take(MARKET_HOME_SHELF_LIMIT)
    val visibleProducts: List<Pair<Product, Store>> get() {
        val merchants = stores.orEmpty().associateBy(Store::id)
        return products.orEmpty().asSequence().mapNotNull { product ->
            merchants[product.storeId]?.let { product to it }
        }.take(MARKET_HOME_SHELF_LIMIT).toList()
    }
}

/** Screen-owned, bounded preview of the existing MARKET catalogue reads. */
@HiltViewModel
class MarketHomeDiscoveryViewModel @Inject constructor(
    private val stores: StoreRepository,
    private val products: ProductRepository,
    private val accountSession: AccountSession,
) : ViewModel() {
    private val _state = MutableStateFlow(MarketHomeDiscoveryState())
    internal val state = _state.asStateFlow()
    private var owner: SessionGeneration? = null
    private var activeChannel: OrderChannel? = null
    private var requestId = 0L
    private var job: Job? = null

    fun ensureLoaded(channel: OrderChannel) {
        activeChannel = channel
        if (channel == OrderChannel.MARKET) {
            load(retry = false)
        } else {
            requestId++
            job?.cancel()
            job = null
        }
    }

    fun retry() = load(retry = true)

    private fun load(retry: Boolean) {
        if (activeChannel != OrderChannel.MARKET || job?.isActive == true) return
        val request = ++requestId
        job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val generation = accountSession.currentGeneration() ?: return@launch
            if (!publish(generation, request) {
                    if (owner != generation) {
                        owner = generation
                        _state.value = MarketHomeDiscoveryState()
                    }
                }) return@launch
            val snapshot = _state.value
            val readStores = snapshot.stores == null && (snapshot.storesError == null || retry)
            val readProducts = snapshot.products == null && (snapshot.productsError == null || retry)
            if (!publish(generation, request) {
                    _state.value = snapshot.copy(
                        storesLoading = readStores, productsLoading = readProducts,
                        storesError = if (readStores) null else snapshot.storesError,
                        productsError = if (readProducts) null else snapshot.productsError,
                    )
                }) return@launch
            coroutineScope {
                if (readStores) launch {
                    val result = stores.getStores(OrderChannel.MARKET)
                    publish(generation, request) {
                        val current = _state.value
                        _state.value = when (result) {
                            is ApiResult.Success -> current.copy(
                                stores = result.data.filter { store ->
                                    store.active && store.id > 0 && store.orderChannel == OrderChannel.MARKET &&
                                        store.type in setOf(StoreType.MARKET, StoreType.GROCERY, StoreType.MEAT_SHOP, StoreType.FISH_MARKET)
                                }.distinctBy(Store::id),
                                storesLoading = false,
                            )
                            is ApiResult.Error -> current.copy(storesLoading = false, storesError = result.message)
                        }
                    }
                }
                if (readProducts) launch {
                    val result = products.getProducts(OrderChannel.MARKET)
                    publish(generation, request) {
                        val current = _state.value
                        _state.value = when (result) {
                            is ApiResult.Success -> current.copy(
                                // The channel endpoint is unpaginated. Retain a bounded candidate set in
                                // server order, then join the authoritative merchant response for display.
                                products = result.data.asSequence().filter { product ->
                                    product.id > 0 && product.active && product.storeId != null && product.orderChannel == OrderChannel.MARKET
                                }.distinctBy(Product::id).take(MARKET_HOME_SHELF_LIMIT * 4).toList(),
                                productsLoading = false,
                            )
                            is ApiResult.Error -> current.copy(productsLoading = false, productsError = result.message)
                        }
                    }
                }
            }
        }
        job?.start()
    }

    private suspend fun publish(generation: SessionGeneration, request: Long, update: () -> Unit): Boolean {
        var published = false
        accountSession.publishIfCurrent(generation) {
            if (activeChannel == OrderChannel.MARKET && requestId == request) {
                update()
                published = true
            }
        }
        return published
    }
}
