package com.thinking.orderapplication.ui.order.history

import com.thinking.orderapplication.domain.model.OrderSummary

data class OrderHistoryUiState(
    val orders: List<OrderSummary> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val nextPage: Int = 0,
    val isLastPage: Boolean = true,
)
