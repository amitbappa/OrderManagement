package com.thinking.orderapplication.ui.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.AddressRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.PaymentMethod
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val cartRepository: CartRepository,
    private val orderRepository: OrderRepository,
    private val addressRepository: AddressRepository,
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
) : ViewModel() {
    // Freeze the channel for this checkout ViewModel's entire lifetime.
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val _uiState = MutableStateFlow(CheckoutUiState())
    val uiState: StateFlow<CheckoutUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            addressRepository.addresses.collect { addresses ->
                _uiState.update { state ->
                    val selected = state.selectedAddressId?.takeIf { id -> addresses.any { it.id == id } }
                        ?: addresses.firstOrNull { it.isDefault }?.id
                        ?: addresses.firstOrNull()?.id
                    state.copy(addresses = addresses, selectedAddressId = selected)
                }
            }
        }
        loadLatestCart()
        loadAddresses()
    }

    fun loadAddresses() {
        viewModelScope.launch {
            when (val result = addressRepository.getAddresses()) {
                is ApiResult.Success -> _uiState.update { state ->
                    val selected = state.selectedAddressId?.takeIf { id -> result.data.any { it.id == id } }
                        ?: result.data.firstOrNull { it.isDefault }?.id
                        ?: result.data.firstOrNull()?.id
                    state.copy(addresses = result.data, selectedAddressId = selected, addressError = null)
                }.also { loadPreview() }
                is ApiResult.Error -> _uiState.update { it.copy(addressError = result.message) }
            }
        }
    }

    fun selectAddress(addressId: Long) {
        if (!_uiState.value.isPlacingOrder && _uiState.value.addresses.any { it.id == addressId }) {
            _uiState.update { it.copy(selectedAddressId = addressId, submissionError = null) }
            loadPreview()
        }
    }

    fun updateDeliveryInstructions(value: String) {
        if (!_uiState.value.isPlacingOrder && value.length <= 1000) {
            _uiState.update { it.copy(deliveryInstructions = value, submissionError = null) }
        }
    }

    fun updateCouponInput(value: String) {
        if (!_uiState.value.isPlacingOrder && value.length <= 40) {
            _uiState.update { it.copy(couponInput = value, couponError = null) }
        }
    }

    fun applyCoupon() {
        val code = _uiState.value.couponInput.trim().uppercase().takeIf(String::isNotEmpty)
        if (code == null) {
            _uiState.update { it.copy(couponError = "Enter a promo code.") }
            return
        }
        _uiState.update { it.copy(activeCouponCode = code, couponInput = code, couponError = null) }
        loadPreview()
    }

    fun removeCoupon() {
        _uiState.update { it.copy(activeCouponCode = null, couponInput = "", couponError = null) }
        loadPreview()
    }

    fun loadPreview() {
        val addressId = _uiState.value.selectedAddressId ?: return
        if (_uiState.value.cart?.items.isNullOrEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPreviewLoading = true, previewError = null) }
            val requestedCoupon = _uiState.value.activeCouponCode
            when (val result = orderRepository.preview(channel, addressId, _uiState.value.deliveryInstructions, requestedCoupon)) {
                is ApiResult.Success -> _uiState.update {
                    val available = result.data.availablePaymentMethods
                    val selected = it.selectedPaymentMethod.takeIf { method -> method.name in available }
                        ?: PaymentMethod.RAZORPAY.takeIf { method -> method.name in available }
                        ?: PaymentMethod.CASH_ON_DELIVERY.takeIf { method -> method.name in available }
                        ?: it.selectedPaymentMethod
                    it.copy(
                        isPreviewLoading = false,
                        preview = result.data,
                        previewError = null,
                        selectedPaymentMethod = selected,
                        couponError = if (requestedCoupon != null) null else it.couponError,
                        storeUnavailable = result.data.storeAvailability?.available == false,
                    )
                }
                is ApiResult.Error -> {
                    if (requestedCoupon != null) {
                        _uiState.update { it.copy(isPreviewLoading = false, activeCouponCode = null, couponError = result.message) }
                        loadPreview()
                    } else _uiState.update {
                        it.copy(
                            isPreviewLoading = false,
                            preview = null,
                            previewError = result.message,
                            storeUnavailable = result.code?.startsWith("STORE_") == true,
                        )
                    }
                }
            }
        }
    }

    fun selectPaymentMethod(method: PaymentMethod) {
        if (_uiState.value.isPlacingOrder) return
        val available = _uiState.value.preview?.availablePaymentMethods.orEmpty()
        if (available.isEmpty() || method.name in available) {
            _uiState.update { it.copy(selectedPaymentMethod = method, submissionError = null) }
        }
    }

    fun loadLatestCart() {
        if (_uiState.value.isPlacingOrder) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            when (val result = cartRepository.getCart(channel)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, cart = result.data)
                }.also { loadPreview() }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, cart = null, loadError = result.message)
                }
            }
        }
    }

    fun placeOrder() {
        val state = _uiState.value
        if (state.isPlacingOrder || state.createdOrder != null) return
        if (state.storeUnavailable) {
            _uiState.update {
                it.copy(submissionError = state.previewError
                    ?: state.preview?.storeAvailability?.customerMessage
                    ?: "This Store is currently unavailable.")
            }
            return
        }
        if (state.cart?.items.isNullOrEmpty()) {
            _uiState.update { it.copy(submissionError = "Your cart is empty.") }
            return
        }
        val addressId = state.selectedAddressId
        if (addressId == null) {
            _uiState.update { it.copy(submissionError = "Select or create a shipping address.") }
            return
        }

        // Set the guard before launching so two immediate taps cannot enqueue
        // separate checkout requests.
        _uiState.update {
            it.copy(isPlacingOrder = true, submissionError = null)
        }

        viewModelScope.launch {
            when (val result = orderRepository.checkout(
                channel,
                addressId,
                state.deliveryInstructions.trim().takeIf(String::isNotEmpty),
                state.preview?.priceBreakdown?.payableAmount,
                state.selectedPaymentMethod,
                state.activeCouponCode,
            )) {
                is ApiResult.Success -> {
                    val refreshedCart = when (val cartResult = cartRepository.getCart(channel)) {
                        is ApiResult.Success -> cartResult.data
                        is ApiResult.Error -> null
                    }
                    _uiState.update {
                        it.copy(
                            isPlacingOrder = false,
                            cart = refreshedCart,
                            createdOrder = result.data,
                        )
                    }
                }
                is ApiResult.Error -> {
                    val refreshedCart = if (result.statusCode in setOf(400, 404, 409)) {
                        when (val cartResult = cartRepository.getCart(channel)) {
                            is ApiResult.Success -> cartResult.data
                            is ApiResult.Error -> state.cart
                        }
                    } else {
                        state.cart
                    }
                    _uiState.update {
                        it.copy(
                            isPlacingOrder = false,
                            cart = refreshedCart,
                            submissionError = result.message,
                        )
                    }
                    if (result.statusCode in setOf(400, 404, 409)) loadPreview()
                }
            }
        }
    }
}
