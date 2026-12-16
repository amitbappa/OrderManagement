package com.thinking.orderapplication.ui.order.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.model.OrderSummary
import com.thinking.orderapplication.ui.order.OrderRouteSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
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
    private val channel = if (unified) null else channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val initialFilter = if (unified) {
        savedStateHandle.get<String>(FILTER_KEY)?.let { runCatching { OrderFilter.valueOf(it) }.getOrNull() } ?: OrderFilter.ALL
    } else if (channel == com.thinking.orderapplication.config.OrderChannel.FOOD) OrderFilter.FOOD else OrderFilter.MARKET
    private val _uiState = MutableStateFlow(OrderHistoryUiState(filter = initialFilter, showFilters = unified))
    val uiState: StateFlow<OrderHistoryUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null
    private val session = OrderRouteSession(viewModelScope, accountSession, registry, savedStateHandle, clear = {
        _uiState.value = OrderHistoryUiState(showFilters = unified)
    })

    init {
        loadFirstPage(isRefresh = false)
    }

    fun retry() = loadFirstPage(isRefresh = false)

    fun refresh() = loadFirstPage(isRefresh = true)

    fun selectFilter(filter: OrderFilter) {
        session.launch { generation ->
            var changed = false
            session.publish(generation) {
                if (unified && filter != _uiState.value.filter) {
                    changed = true
                    savedStateHandle[FILTER_KEY] = filter.name
                    loadJob?.cancel()
                    _uiState.value = OrderHistoryUiState(filter = filter, showFilters = true)
                }
            }
            if (changed) loadFirstPage(isRefresh = false)
        }
    }

    fun openOrder(order: OrderSummary, navigate: (OrderSummary) -> Unit) {
        session.launch { generation ->
            session.publish(generation) {
                if (_uiState.value.orders.any { it.id == order.id && it.orderChannel == order.orderChannel }) navigate(order)
            }
        }
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoading || state.isRefreshing || state.isLoadingMore || state.isLastPage) return
        _uiState.update { it.copy(isLoadingMore = true) }
        loadPage(page = state.nextPage, replace = false)
    }

    private fun loadFirstPage(isRefresh: Boolean) {
        val state = _uiState.value
        if (state.isLoadingMore || state.isRefreshing || (state.isLoading && !isRefresh)) {
            if (state.isLoading && state.orders.isEmpty() && !isRefresh) {
                loadPage(page = 0, replace = true)
            }
            return
        }
        _uiState.update {
            it.copy(
                isLoading = !isRefresh,
                isRefreshing = isRefresh,
                errorMessage = null,
            )
        }
        loadPage(page = 0, replace = true)
    }

    private fun loadPage(page: Int, replace: Boolean) {
        val requestedFilter = _uiState.value.filter
        loadJob?.cancel()
        loadJob = session.launch { generation ->
            val result = orderRepository.getMyOrders(requestedFilter.channel, page, PAGE_SIZE)
            session.publish(generation) {
                _uiState.update { state ->
                    if (state.filter != requestedFilter) return@update state
                    when (result) {
                        is ApiResult.Success -> {
                            val orders = if (replace) result.data.orders else state.orders + result.data.orders
                            state.copy(
                                orders = orders.distinctBy { it.id }, isLoading = false, isRefreshing = false,
                                isLoadingMore = false, errorMessage = null, nextPage = result.data.page + 1,
                                isLastPage = result.data.isLast,
                            )
                        }
                        is ApiResult.Error -> state.copy(
                            isLoading = false, isRefreshing = false, isLoadingMore = false, errorMessage = result.message,
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val PAGE_SIZE = 20
        const val UNIFIED_ARGUMENT = "unifiedAccountExperience"
        private const val FILTER_KEY = "orderFilter"
    }
}
