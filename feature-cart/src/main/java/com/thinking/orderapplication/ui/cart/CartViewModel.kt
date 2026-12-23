package com.thinking.orderapplication.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.config.LegacyMarketAppConfiguration
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.MarketCheckoutSession
import com.thinking.orderapplication.domain.auth.InactiveMarketCheckoutSession
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.common.ApiResult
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
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
    configuration: AppConfiguration = LegacyMarketAppConfiguration,
    checkoutSession: MarketCheckoutSession = InactiveMarketCheckoutSession,
) : ViewModel() {
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val groupedMarket = channel == OrderChannel.MARKET && configuration.marketBasketEnabled
    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            cartRepository.cart(channel).collect { cart ->
                if (cart != null) _uiState.update { it.copy(isLoading = false, cart = cart) }
                else if (groupedMarket && _uiState.value.cart != null) _uiState.value = CartUiState()
            }
        }
        if (groupedMarket) viewModelScope.launch {
            checkoutSession.pendingMarketCheckout.collect { checkout ->
                _uiState.update { it.copy(pendingMarketCheckout = checkout) }
            }
        }
        loadCart()
    }

    fun refreshMarketOnResume() {
        if (groupedMarket && !_uiState.value.isLoading) loadCart()
    }

    fun loadCart() {
        if (hasItemOperation()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = cartRepository.getCart(channel)) {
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
            when (val result = cartRepository.updateQuantity(channel, cartItemId, quantity)) {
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
            when (val result = cartRepository.removeItem(channel, cartItemId)) {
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

    fun requestClearCart() {
        val state = _uiState.value
        if (state.cart?.items.isNullOrEmpty() || hasItemOperation()) return
        _uiState.update {
            it.copy(
                isClearConfirmationVisible = true,
                clearCartErrorMessage = null,
            )
        }
    }

    fun dismissClearCart() {
        if (_uiState.value.isClearingCart) return
        _uiState.update {
            it.copy(
                isClearConfirmationVisible = false,
                clearCartErrorMessage = null,
            )
        }
    }

    fun confirmClearCart() {
        val state = _uiState.value
        if (state.cart?.items.isNullOrEmpty() || hasItemOperation()) return
        _uiState.update {
            it.copy(
                isClearingCart = true,
                clearCartErrorMessage = null,
            )
        }
        viewModelScope.launch {
            when (val result = cartRepository.clearCart(channel)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        cart = result.data,
                        isClearingCart = false,
                        isClearConfirmationVisible = false,
                        clearCartErrorMessage = null,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isClearingCart = false,
                        clearCartErrorMessage = result.message,
                    )
                }
            }
        }
    }

    fun clearOperationMessage() {
        _uiState.update { it.copy(operationMessage = null) }
    }

    private fun hasItemOperation(): Boolean =
        _uiState.value.updatingItemId != null ||
            _uiState.value.removingItemId != null ||
            _uiState.value.isClearingCart
}
