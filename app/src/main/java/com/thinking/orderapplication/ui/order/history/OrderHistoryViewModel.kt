package com.thinking.orderapplication.ui.order.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OrderHistoryViewModel @Inject constructor(
    private val orderRepository: OrderRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(OrderHistoryUiState())
    val uiState: StateFlow<OrderHistoryUiState> = _uiState.asStateFlow()

    init {
        loadFirstPage(isRefresh = false)
    }

    fun retry() = loadFirstPage(isRefresh = false)

    fun refresh() = loadFirstPage(isRefresh = true)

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
        viewModelScope.launch {
            when (val result = orderRepository.getMyOrders(page, PAGE_SIZE)) {
                is ApiResult.Success -> _uiState.update { state ->
                    val orders = if (replace) {
                        result.data.orders
                    } else {
                        state.orders + result.data.orders
                    }
                    state.copy(
                        orders = orders.distinctBy { it.id },
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        errorMessage = null,
                        nextPage = result.data.page + 1,
                        isLastPage = result.data.isLast,
                    )
                }

                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    companion object {
        const val PAGE_SIZE = 20
    }
}
