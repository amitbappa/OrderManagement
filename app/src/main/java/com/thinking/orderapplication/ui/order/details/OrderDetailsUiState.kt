package com.thinking.orderapplication.ui.order.details

import com.thinking.orderapplication.domain.model.Order

data class OrderDetailsUiState(
    val isLoading: Boolean = true,
    val order: Order? = null,
    val errorMessage: String? = null,
    val statusCode: Int? = null,
)
