package com.thinking.orderapplication.ui.order.details

import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderStatusHistoryEntry
import com.thinking.orderapplication.domain.model.Payment
import com.thinking.orderapplication.domain.model.ShipmentTracking

data class OrderDetailsUiState(
    val isLoading: Boolean = true,
    val order: Order? = null,
    val errorMessage: String? = null,
    val statusCode: Int? = null,
    val history: List<OrderStatusHistoryEntry> = emptyList(),
    val tracking: ShipmentTracking? = null,
    val trackingMessage: String? = null,
    val payment: Payment? = null,
    val isCancelling: Boolean = false,
    val operationMessage: String? = null,
)
