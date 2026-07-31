package com.thinking.orderapplication.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.ui.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CartViewModel @Inject constructor(
    private val cartRepository: CartRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    init {
        loadCart()
    }

    fun loadCart() {
        if (hasItemOperation()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = cartRepository.getCart()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, cart = result.data)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, cart = null, errorMessage = result.message)
                }
            }
        }
    }

    fun updateQuantity(cartItemId: Long, quantity: Int) {
        if (quantity < 1 || hasItemOperation()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updatingItemId = cartItemId,
                    operationMessage = null,
                )
            }
            when (val result = cartRepository.updateQuantity(cartItemId, quantity)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        cart = result.data,
                        updatingItemId = null,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        updatingItemId = null,
                        operationMessage = result.message,
                    )
                }
            }
        }
    }

    fun removeItem(cartItemId: Long) {
        if (hasItemOperation()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    removingItemId = cartItemId,
                    operationMessage = null,
                )
            }
            when (val result = cartRepository.removeItem(cartItemId)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        cart = result.data,
                        removingItemId = null,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        removingItemId = null,
                        operationMessage = result.message,
                    )
                }
            }
        }
    }

    fun clearOperationMessage() {
        _uiState.update { it.copy(operationMessage = null) }
    }

    private fun hasItemOperation(): Boolean =
        _uiState.value.updatingItemId != null || _uiState.value.removingItemId != null
}
