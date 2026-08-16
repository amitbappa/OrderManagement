package com.thinking.orderapplication.ui.order.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.PaymentRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.StoreFulfillmentStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OrderDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
    private val paymentRepository: PaymentRepository,
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
) : ViewModel() {
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val orderId: Long = checkNotNull(savedStateHandle[ORDER_ID_KEY])
    private val _uiState = MutableStateFlow(OrderDetailsUiState())
    val uiState: StateFlow<OrderDetailsUiState> = _uiState.asStateFlow()

    init {
        loadOrder()
    }

    fun loadOrder() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, statusCode = null)
            }
            when (val result = orderRepository.getOrderDetails(orderId, channel)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, order = result.data)
                }.also { loadRelatedData() }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        order = null,
                        errorMessage = result.message,
                        statusCode = result.statusCode,
                    )
                }
            }
        }
    }

    private fun loadRelatedData() {
        viewModelScope.launch {
            when (val result = orderRepository.getOrderHistory(orderId, channel)) {
                is ApiResult.Success -> _uiState.update { it.copy(history = result.data) }
                is ApiResult.Error -> Unit
            }
            when (val result = orderRepository.getTracking(orderId, channel)) {
                is ApiResult.Success -> _uiState.update { it.copy(tracking = result.data, trackingMessage = null) }
                is ApiResult.Error -> _uiState.update {
                    it.copy(tracking = null, trackingMessage = "Tracking is unavailable for this order.")
                }
            }
            when (val result = paymentRepository.getForOrder(orderId)) {
                is ApiResult.Success -> _uiState.update { it.copy(payment = result.data) }
                is ApiResult.Error -> if (result.statusCode != 404) {
                    _uiState.update { it.copy(operationMessage = result.message) }
                }
            }
        }
    }

    fun cancelOrder() {
        val order = _uiState.value.order ?: return
        if (_uiState.value.isCancelling || order.mappedStatus !in setOf(
                OrderStatus.CREATED,
                OrderStatus.CONFIRMED,
            ) || (order.storeFulfillmentStatus != StoreFulfillmentStatus.LEGACY_UNTRACKED
                && order.storeFulfillmentStatus != StoreFulfillmentStatus.PENDING_ACCEPTANCE)) return
        _uiState.update { it.copy(isCancelling = true, operationMessage = null) }
        viewModelScope.launch {
            when (val result = orderRepository.cancelOrder(orderId, channel)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isCancelling = false, order = result.data, operationMessage = "Order cancelled.") }
                    loadRelatedData()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isCancelling = false, operationMessage = result.message)
                }
            }
        }
    }

    fun refreshTracking() = loadRelatedData()

    companion object {
        const val ORDER_ID_KEY = "orderId"
    }
}
