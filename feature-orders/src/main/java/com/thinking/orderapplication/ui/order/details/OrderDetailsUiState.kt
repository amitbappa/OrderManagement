package com.thinking.orderapplication.ui.order.details

import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderStatusHistoryEntry
import com.thinking.orderapplication.domain.model.Payment
import com.thinking.orderapplication.domain.model.ShipmentTracking
import com.thinking.orderapplication.domain.model.SupportCase

data class OrderDetailsUiState(
    val isLoading: Boolean = true,
    val order: Order? = null,
    val errorMessage: String? = null,
    val statusCode: Int? = null,
    val history: List<OrderStatusHistoryEntry> = emptyList(),
    val tracking: ShipmentTracking? = null,
    val trackingMessage: String? = null,
    val payment: Payment? = null,
    val supplyRefunds: com.thinking.orderapplication.domain.model.SupplyRefundSummary? = null,
    val supplyRefundMessage: String? = null,
    val isCancelling: Boolean = false,
    val operationMessage: String? = null,
    val supportCases: List<SupportCase> = emptyList(),
    val supportLoading: Boolean = false,
    val supportSubmitting: Boolean = false,
    val supportMessage: String? = null,
)
