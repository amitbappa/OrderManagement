package com.thinking.orderapplication.ui.order.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.OrderSummary
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.ui.order.OrderRouteSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class OrderHistoryViewModel @Inject constructor(
    private val orderRepository: OrderRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
    accountSession: AccountSession,
    registry: AccountScopedStateRegistry,
) : ViewModel() {
    private val unified = savedStateHandle[UNIFIED_ARGUMENT] ?: false
    private val initialFilter = when {
        unified -> OrderFilter.ALL
        channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT]) == OrderChannel.FOOD -> OrderFilter.FOOD
        else -> OrderFilter.MARKET
    }
    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<OrderHistoryUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null
    private val session = OrderRouteSession(
        viewModelScope, accountSession, registry, savedStateHandle,
        clear = {
            clearSavedPosition()
            _uiState.value = initialState()
        },
        restore = { owned ->
            if (owned) {
                val savedFilter = OrderFilter.entries.firstOrNull { it.name == savedStateHandle.get<String>(FILTER_KEY) }
                if (unified && savedFilter != null) _uiState.value = initialState(savedFilter)
            } else {
                clearSavedPosition()
            }
        },
    )

    init {
        loadPage(page = 0, replace = true, restoring = true)
    }

    fun retry() = loadFirstPage(isRefresh = false)

    fun refresh() = loadFirstPage(isRefresh = true)

    fun selectFilter(filter: OrderFilter) {
        session.launch { generation ->
            var changed = false
            session.publish(generation) {
                if (unified && filter != _uiState.value.filter) {
                    changed = true
                    savedStateHandle.remove<LongArray>(ANCHOR_KEY)
                    savedStateHandle[FILTER_KEY] = filter.name
                    loadJob?.cancel()
                    _uiState.value = initialState(filter)
                }
            }
            if (changed) loadPage(page = 0, replace = true)
        }
    }

    internal suspend fun scrollAnchor(filter: OrderFilter): OrderHistoryScrollAnchor? {
        var anchor: OrderHistoryScrollAnchor? = null
        session.withCurrent {
            if (_uiState.value.filter == filter) anchor = readAnchor()
        }
        return anchor
    }

    internal suspend fun saveScrollAnchor(filter: OrderFilter, anchor: OrderHistoryScrollAnchor) {
        session.withCurrent { saveScrollIfVisible(filter, anchor) }
    }

    internal fun openOrder(
        order: OrderSummary,
        filter: OrderFilter,
        anchor: OrderHistoryScrollAnchor?,
        navigate: (OrderSummary) -> Unit,
    ) {
        session.launch { generation ->
            session.publish(generation) {
                val state = _uiState.value
                if (state.filter != filter) return@publish
                val currentOrder = state.orders.firstOrNull { it.id == order.id && it.orderChannel == order.orderChannel }
                    ?: return@publish
                anchor?.let { saveScrollIfVisible(filter, it) }
                navigate(currentOrder)
            }
        }
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (!state.canLoadMore) return
        if (_uiState.compareAndSet(state, state.copy(isLoadingMore = true, errorMessage = null))) {
            loadPage(page = state.nextPage, replace = false)
        }
    }

    private fun loadFirstPage(isRefresh: Boolean) {
        val state = _uiState.value
        if (state.isRequestActive) return
        val loading = state.copy(isLoading = !isRefresh, isRefreshing = isRefresh, errorMessage = null)
        // Teardown can clear this route on a different dispatcher. Never copy its old rows back into it.
        if (_uiState.compareAndSet(state, loading)) loadPage(page = 0, replace = true)
    }

    private fun loadPage(page: Int, replace: Boolean, restoring: Boolean = false) {
        loadJob?.cancel()
        loadJob = session.launch { generation ->
            val state = _uiState.value
            val requestedFilter = state.filter
            // Reload only the page depth the same owner previously loaded. Summaries never enter saved state.
            var pageLimit = page + 1
            if (restoring && !session.publish(generation) {
                    pageLimit = readAnchor()?.loadedPages?.coerceAtLeast(1) ?: 1
                }
            ) return@launch
            val orders = (if (replace) emptyList() else state.orders).associateByTo(linkedMapOf()) { it.id }
            var nextPage = page
            var lastPage = state.isLastPage
            var error: String? = null
            do {
                val result = orderRepository.getMyOrders(requestedFilter.channel, nextPage, PAGE_SIZE)
                currentCoroutineContext().ensureActive()
                when (result) {
                    is ApiResult.Success -> {
                        result.data.orders.forEach { orders.putIfAbsent(it.id, it) }
                        lastPage = result.data.isLast
                        val followingPage = result.data.page + 1
                        if (followingPage <= nextPage) break
                        nextPage = followingPage
                    }
                    is ApiResult.Error -> {
                        error = result.message
                        break
                    }
                }
            } while (!lastPage && nextPage < pageLimit)
            session.publish(generation) {
                val current = _uiState.value
                if (current.filter != requestedFilter) return@publish
                // A failed refresh keeps the previously published page and its pagination cursor.
                val keepCurrent = error != null && nextPage == page
                _uiState.value = current.copy(
                    orders = if (keepCurrent) current.orders else orders.values.toList(),
                    isLoading = false, isRefreshing = false, isLoadingMore = false,
                    errorMessage = error,
                    nextPage = if (keepCurrent) current.nextPage else nextPage,
                    isLastPage = if (keepCurrent) current.isLastPage else lastPage,
                )
            }
        }
    }

    private fun initialState(filter: OrderFilter = initialFilter) =
        OrderHistoryUiState(filter = filter, showFilters = unified)

    private fun saveScrollIfVisible(filter: OrderFilter, anchor: OrderHistoryScrollAnchor) {
        val state = _uiState.value
        if (state.filter == filter && state.orders.any { it.id == anchor.orderId }) {
            savedStateHandle[ANCHOR_KEY] = anchor.copy(loadedPages = state.nextPage).save()
        }
    }

    private fun readAnchor() = OrderHistoryScrollAnchor.restore(savedStateHandle[ANCHOR_KEY])

    private fun clearSavedPosition() {
        savedStateHandle.remove<String>(FILTER_KEY)
        savedStateHandle.remove<LongArray>(ANCHOR_KEY)
    }

    companion object {
        const val PAGE_SIZE = 20
        const val UNIFIED_ARGUMENT = "unifiedAccountExperience"
        private const val FILTER_KEY = "orderFilter"
        private const val ANCHOR_KEY = "orderHistoryScrollAnchor"
    }
}
