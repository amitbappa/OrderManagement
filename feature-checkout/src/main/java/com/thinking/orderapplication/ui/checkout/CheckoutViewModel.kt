package com.thinking.orderapplication.ui.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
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
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val cartRepository: CartRepository,
    private val orderRepository: OrderRepository,
    private val addressRepository: AddressRepository,
    private val accountSession: AccountSession,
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
    private val _uiState = MutableStateFlow(CheckoutUiState(
        supplyTaxQa = supplyTaxQa,
        deliveryInstructions = savedStateHandle[INSTRUCTIONS_KEY] ?: "",
        selectedPaymentMethod = restoredPaymentMethod,
        couponInput = savedStateHandle[COUPON_INPUT_KEY] ?: "",
        activeCouponCode = savedStateHandle[ACTIVE_COUPON_KEY],
    ))
    val uiState: StateFlow<CheckoutUiState> = _uiState.asStateFlow()
    private val _navigationEvent = MutableStateFlow<CheckoutNavigationEvent?>(null)
    val navigationEvent: StateFlow<CheckoutNavigationEvent?> = _navigationEvent.asStateFlow()

    private var previewGeneration = 0L

    private val routeSession = viewModelScope.async {
        val current = accountSession.currentGeneration() ?: return@async null
        val saved = savedStateHandle.get<String>(ROUTE_SESSION_KEY)
        if (saved == null || saved == current.id) current else null
    }

    init {
        launchForSession { session ->
            addressRepository.addresses.collect { addresses ->
                var selectionChanged = false
                accountSession.publishIfCurrent(session) { selectionChanged = showAddresses(addresses) }
                if (selectionChanged) loadPreview()
            }
        }
        loadLatestCart()
        loadAddresses()
    }

    private fun launchForSession(action: suspend (SessionGeneration) -> Unit) = viewModelScope.launch {
        val session = routeSession.await() ?: return@launch
        if (accountSession.publishIfCurrent(session) {}) withContext(session) { action(session) }
    }

    private suspend fun restoreExistingOrder(session: SessionGeneration): Boolean {
        val id = savedStateHandle.get<Long>(EXISTING_ORDER_KEY)
        val method = savedStateHandle.get<String>(EXISTING_PAYMENT_METHOD_KEY)
            ?.let { runCatching { PaymentMethod.valueOf(it) }.getOrNull() }
        if (id != null && method != null && savedStateHandle.get<String>(ROUTE_SESSION_KEY) == null) {
            // Older saved routes did not identify their session. Verify ownership before restoring.
            val result = orderRepository.getOrderDetails(id, channel)
            if (result !is ApiResult.Success || result.data.id != id) {
                accountSession.publishIfCurrent(session) {
                    _uiState.update { it.copy(isLoading = false, loadError = (result as? ApiResult.Error)?.message
                        ?: "This order is not available.") }
                }
                return false
            }
        }
        return accountSession.publishIfCurrent(session) {
            savedStateHandle[ROUTE_SESSION_KEY] = session.id
            if (id != null && method != null && _uiState.value.existingOrderId == null) {
                _uiState.update { it.copy(existingOrderId = id, existingPaymentMethod = method) }
                if (savedStateHandle.get<Boolean>(NAVIGATION_PENDING_KEY) == true) {
                    _navigationEvent.value = CheckoutNavigationEvent(id, method)
                }
            }
        }
    }

    fun loadAddresses() {
        launchForSession { session ->
            val result = addressRepository.getAddresses()
            accountSession.publishIfCurrent(session) {
                when (result) {
                    is ApiResult.Success -> {
                        showAddresses(addressRepository.addresses.value)
                        _uiState.update { it.copy(addressError = null) }
                        loadPreview()
                    }
                    is ApiResult.Error -> _uiState.update { it.copy(addressError = result.message) }
                }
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
        launchForSession { session ->
            val requestedCoupon = requestState.activeCouponCode
            val result = orderRepository.preview(channel, addressId, requestState.deliveryInstructions,
                requestedCoupon, requestState.selectedPaymentMethod)
            accountSession.publishIfCurrent(session) {
                if (generation != previewGeneration || _uiState.value.selectedAddressId != addressId ||
                    !addressIsCurrent(addressId)
                ) return@publishIfCurrent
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
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        launchForSession { session ->
            if (!restoreExistingOrder(session)) return@launchForSession
            val result = cartRepository.getCart(channel)
            accountSession.publishIfCurrent(session) {
                when (result) {
                    is ApiResult.Success -> {
                        _uiState.update { it.copy(isLoading = false, cart = result.data) }
                        loadPreview()
                    }
                    is ApiResult.Error -> _uiState.update {
                        it.copy(isLoading = false, cart = null, loadError = result.message)
                    }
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

        launchForSession { session ->
            if (!addressIsCurrent(addressId)) {
                accountSession.publishIfCurrent(session) { _uiState.update { it.copy(isPlacingOrder = false) } }
                return@launchForSession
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
                    val saved = accountSession.publishIfCurrent(session) {
                        savedStateHandle[EXISTING_ORDER_KEY] = result.data.id
                        savedStateHandle[EXISTING_PAYMENT_METHOD_KEY] = paymentMethod.name
                        savedStateHandle[NAVIGATION_PENDING_KEY] = true
                    }
                    if (!saved) return@launchForSession
                    val refreshedCart = (cartRepository.getCart(channel) as? ApiResult.Success)?.data
                    accountSession.publishIfCurrent(session) {
                        _uiState.update {
                            it.copy(
                                isPlacingOrder = false,
                                cart = refreshedCart,
                                createdOrder = result.data,
                                existingOrderId = result.data.id,
                                existingPaymentMethod = paymentMethod,
                            )
                        }
                        _navigationEvent.value = CheckoutNavigationEvent(result.data.id, paymentMethod, newOrderCreatedInProcess = true)
                    }
                }
                is ApiResult.Error -> {
                    if (!accountSession.publishIfCurrent(session) {}) return@launchForSession
                    val refreshQuote = result.statusCode in setOf(400, 404, 409)
                    val refreshedCart = if (refreshQuote) {
                        when (val cartResult = cartRepository.getCart(channel)) {
                            is ApiResult.Success -> cartResult.data
                            is ApiResult.Error -> state.cart
                        }
                    } else {
                        state.cart
                    }
                    accountSession.publishIfCurrent(session) {
                        _uiState.update {
                            it.copy(isPlacingOrder = false, cart = refreshedCart, submissionError = result.message)
                        }
                        if (refreshQuote) loadPreview()
                    }
                }
            }
        }
    }

    suspend fun navigateToCreatedOrder(event: CheckoutNavigationEvent, navigate: (CheckoutNavigationEvent) -> Unit) {
        val session = routeSession.await() ?: return
        accountSession.publishIfCurrent(session) {
            if (_navigationEvent.compareAndSet(event, null)) {
                savedStateHandle[NAVIGATION_PENDING_KEY] = false
                navigate(event)
            }
        }
    }

    suspend fun resumePayment(orderId: Long, navigate: (Long) -> Unit) {
        val session = routeSession.await() ?: return
        accountSession.publishIfCurrent(session) {
            if (_uiState.value.existingOrderId == orderId) navigate(orderId)
        }
    }

    fun paymentReturned(message: String) {
        _uiState.update { it.copy(submissionError = message) }
    }

    companion object {
        private const val ROUTE_SESSION_KEY = "checkoutSessionGeneration"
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
