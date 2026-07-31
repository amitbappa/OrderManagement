package com.thinking.orderapplication.ui.order.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.ui.common.ApiResult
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
) : ViewModel() {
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
            when (val result = orderRepository.getOrderDetails(orderId)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, order = result.data)
                }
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

    companion object {
        const val ORDER_ID_KEY = "orderId"
    }
}
