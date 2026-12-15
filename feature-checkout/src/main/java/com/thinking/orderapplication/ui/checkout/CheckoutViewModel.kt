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
import com.thinking.orderapplication.domain.model.Address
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
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
    @javax.inject.Named("syntheticSupplyCheckout") private val supplyTaxQa: Boolean = false,
) : ViewModel() {
    // Freeze the channel for this checkout ViewModel's entire lifetime.
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val restoredPaymentMethod = savedStateHandle.get<String>(PAYMENT_METHOD_KEY)
        ?.let { runCatching { PaymentMethod.valueOf(it) }.getOrNull() }
        ?.takeIf { if (supplyTaxQa) it != PaymentMethod.RAZORPAY else it != PaymentMethod.SANDBOX }
        ?: if (supplyTaxQa) PaymentMethod.SANDBOX else PaymentMethod.RAZORPAY
    private val restoredExistingPaymentMethod = savedStateHandle.get<String>(EXISTING_PAYMENT_METHOD_KEY)
        ?.let { runCatching { PaymentMethod.valueOf(it) }.getOrNull() }
    private val _uiState = MutableStateFlow(CheckoutUiState(
        supplyTaxQa = supplyTaxQa,
        deliveryInstructions = savedStateHandle[INSTRUCTIONS_KEY] ?: "",
        selectedPaymentMethod = restoredPaymentMethod,
        couponInput = savedStateHandle[COUPON_INPUT_KEY] ?: "",
        activeCouponCode = savedStateHandle[ACTIVE_COUPON_KEY],
        existingOrderId = savedStateHandle[EXISTING_ORDER_KEY],
        existingPaymentMethod = restoredExistingPaymentMethod,
    ))
    val uiState: StateFlow<CheckoutUiState> = _uiState.asStateFlow()
    private val _navigationEvent = MutableStateFlow<CheckoutNavigationEvent?>(
        if (savedStateHandle.get<Boolean>(NAVIGATION_PENDING_KEY) == true) {
            val orderId = savedStateHandle.get<Long>(EXISTING_ORDER_KEY)
            val method = restoredExistingPaymentMethod
            if (orderId != null && method != null) CheckoutNavigationEvent(orderId, method) else null
        } else null,
    )
    val navigationEvent: StateFlow<CheckoutNavigationEvent?> = _navigationEvent.asStateFlow()

    private var previewGeneration = 0L

    init {
        viewModelScope.launch {
            addressRepository.addresses.collect { addresses ->
                if (showAddresses(addresses)) loadPreview()
            }
        }
        loadLatestCart()
        loadAddresses()
    }

    fun loadAddresses() {
        viewModelScope.launch {
            when (val result = addressRepository.getAddresses()) {
                is ApiResult.Success -> {
                    showAddresses(addressRepository.addresses.value)
                    _uiState.update { it.copy(addressError = null) }
                    loadPreview()
                }
                is ApiResult.Error -> _uiState.update { it.copy(addressError = result.message) }
            }
        }
    }

    private fun showAddresses(addresses: List<Address>): Boolean {
        val state = _uiState.value
        val previouslySelected = state.selectedAddressId
        val preferred = previouslySelected ?: savedStateHandle.get<Long>(ADDRESS_KEY)
        val selected = preferred?.takeIf { id -> addresses.any { it.id == id } }
            ?: addresses.firstOrNull { it.isDefault }?.id
            ?: addresses.firstOrNull()?.id
        if (selected == previouslySelected) {
            _uiState.update { it.copy(addresses = addresses) }
            return false
        }
        if (selected == null) savedStateHandle.remove<Long>(ADDRESS_KEY)
        else savedStateHandle[ADDRESS_KEY] = selected
        previewGeneration++
        _uiState.update {
            it.copy(
                addresses = addresses,
                selectedAddressId = selected,
                isPreviewLoading = false,
                preview = null,
                previewError = null,
                storeUnavailable = false,
            )
        }
        return selected != null
    }

    private fun addressIsCurrent(addressId: Long): Boolean =
        addressRepository.addresses.value.any { it.id == addressId }

    fun selectAddress(addressId: Long) {
        if (!_uiState.value.isPlacingOrder && addressIsCurrent(addressId)) {
            _uiState.update { it.copy(selectedAddressId = addressId, submissionError = null) }
            savedStateHandle[ADDRESS_KEY] = addressId
            loadPreview()
        }
    }

    fun updateDeliveryInstructions(value: String) {
        if (!_uiState.value.isPlacingOrder && value.length <= 1000) {
            _uiState.update { it.copy(deliveryInstructions = value, submissionError = null) }
            savedStateHandle[INSTRUCTIONS_KEY] = value
        }
    }

    fun updateCouponInput(value: String) {
        if (!_uiState.value.isPlacingOrder && value.length <= 40) {
            _uiState.update { it.copy(couponInput = value, couponError = null) }
            savedStateHandle[COUPON_INPUT_KEY] = value
        }
    }

    fun applyCoupon() {
        val code = _uiState.value.couponInput.trim().uppercase().takeIf(String::isNotEmpty)
        if (code == null) {
            _uiState.update { it.copy(couponError = "Enter a promo code.") }
            return
        }
        _uiState.update { it.copy(activeCouponCode = code, couponInput = code, couponError = null) }
        savedStateHandle[ACTIVE_COUPON_KEY] = code
        savedStateHandle[COUPON_INPUT_KEY] = code
        loadPreview()
    }

    fun removeCoupon() {
        _uiState.update { it.copy(activeCouponCode = null, couponInput = "", couponError = null) }
        savedStateHandle.remove<String>(ACTIVE_COUPON_KEY)
        savedStateHandle[COUPON_INPUT_KEY] = ""
        loadPreview()
    }

    fun loadPreview() {
        val addressId = _uiState.value.selectedAddressId ?: return
        if (!addressIsCurrent(addressId) || _uiState.value.cart?.items.isNullOrEmpty()) return
        val generation = ++previewGeneration
        val requestState = _uiState.value
        _uiState.update { it.copy(isPreviewLoading = true, previewError = null) }
        viewModelScope.launch {
            val requestedCoupon = requestState.activeCouponCode
            val result = orderRepository.preview(channel, addressId, requestState.deliveryInstructions,
                requestedCoupon, requestState.selectedPaymentMethod)
            if (generation != previewGeneration || _uiState.value.selectedAddressId != addressId ||
                !addressIsCurrent(addressId)
            ) return@launch
            when (result) {
                is ApiResult.Success -> _uiState.update {
                    val codUnavailable = it.selectedPaymentMethod == PaymentMethod.CASH_ON_DELIVERY &&
                        PaymentMethod.CASH_ON_DELIVERY.name !in result.data.availablePaymentMethods
                    it.copy(
                        isPreviewLoading = false,
                        preview = result.data,
                        previewError = null,
                        submissionError = if (codUnavailable) {
                            "Cash on delivery is no longer available. Select Pay Online and review the new total."
                        } else it.submissionError,
                        couponError = if (requestedCoupon != null) null else it.couponError,
                        storeUnavailable = result.data.storeAvailability?.available == false,
                    )
                }
                is ApiResult.Error -> {
                    if (requestedCoupon != null && (result.statusCode == 400 || result.code?.startsWith("PROMOTION_") == true)) {
                        savedStateHandle.remove<String>(ACTIVE_COUPON_KEY)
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
        if (method.name in available && method != _uiState.value.selectedPaymentMethod) {
            _uiState.update { it.copy(selectedPaymentMethod = method, submissionError = null) }
            savedStateHandle[PAYMENT_METHOD_KEY] = method.name
            loadPreview()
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
        if (state.isPlacingOrder || state.createdOrder != null || state.existingOrderId != null) return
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
        if (addressId == null || !addressIsCurrent(addressId)) {
            _uiState.update { it.copy(submissionError = "Select or create a shipping address.") }
            return
        }

        val preview = state.preview
        if (state.isPreviewLoading || preview == null ||
            state.selectedPaymentMethod.name !in preview.availablePaymentMethods ||
            (preview.quotedPaymentMethod != null && preview.quotedPaymentMethod != state.selectedPaymentMethod.name)
        ) return

        // Set the guard before launching so two immediate taps cannot enqueue
        // separate checkout requests.
        _uiState.update {
            it.copy(isPlacingOrder = true, submissionError = null)
        }

        viewModelScope.launch {
            if (!addressIsCurrent(addressId)) {
                _uiState.update { it.copy(isPlacingOrder = false) }
                return@launch
            }
            when (val result = orderRepository.checkout(
                channel,
                addressId,
                state.deliveryInstructions.trim().takeIf(String::isNotEmpty),
                preview.priceBreakdown.payableAmount,
                state.selectedPaymentMethod,
                state.activeCouponCode,
                preview.quoteVersion,
            )) {
                is ApiResult.Success -> {
                    val paymentMethod = result.data.paymentMethod ?: state.selectedPaymentMethod
                    savedStateHandle[EXISTING_ORDER_KEY] = result.data.id
                    savedStateHandle[EXISTING_PAYMENT_METHOD_KEY] = paymentMethod.name
                    savedStateHandle[NAVIGATION_PENDING_KEY] = true
                    val refreshedCart = when (val cartResult = cartRepository.getCart(channel)) {
                        is ApiResult.Success -> cartResult.data
                        is ApiResult.Error -> null
                    }
                    _uiState.update {
                        it.copy(
                            isPlacingOrder = false,
                            cart = refreshedCart,
                            createdOrder = result.data,
                            existingOrderId = result.data.id,
                            existingPaymentMethod = paymentMethod,
                        )
                    }
                    _navigationEvent.value = CheckoutNavigationEvent(result.data.id, paymentMethod)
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

    fun consumeNavigationEvent(event: CheckoutNavigationEvent) {
        if (_navigationEvent.compareAndSet(event, null)) {
            savedStateHandle[NAVIGATION_PENDING_KEY] = false
        }
    }

    fun paymentReturned(message: String) {
        _uiState.update { it.copy(submissionError = message) }
    }

    companion object {
        private const val ADDRESS_KEY = "checkoutAddressId"
        private const val INSTRUCTIONS_KEY = "checkoutInstructions"
        private const val PAYMENT_METHOD_KEY = "checkoutPaymentMethod"
        private const val COUPON_INPUT_KEY = "checkoutCouponInput"
        private const val ACTIVE_COUPON_KEY = "checkoutActiveCoupon"
        private const val EXISTING_ORDER_KEY = "checkoutExistingOrderId"
        private const val EXISTING_PAYMENT_METHOD_KEY = "checkoutExistingPaymentMethod"
        private const val NAVIGATION_PENDING_KEY = "checkoutNavigationPending"
    }
}
