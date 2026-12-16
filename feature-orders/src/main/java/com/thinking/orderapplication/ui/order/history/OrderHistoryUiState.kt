package com.thinking.orderapplication.ui.order.history

import com.thinking.orderapplication.domain.model.OrderSummary
import com.thinking.orderapplication.config.OrderChannel

enum class OrderFilter(val channel: OrderChannel?) {
    ALL(null), FOOD(OrderChannel.FOOD), MARKET(OrderChannel.MARKET),
}

data class OrderHistoryUiState(
    val orders: List<OrderSummary> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val nextPage: Int = 0,
    val isLastPage: Boolean = true,
    val filter: OrderFilter = OrderFilter.ALL,
    val showFilters: Boolean = false,
) {
    val isRequestActive: Boolean get() = isLoading || isRefreshing || isLoadingMore
    val canLoadMore: Boolean get() = !isLastPage && !isRequestActive
}
