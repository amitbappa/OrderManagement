package com.thinking.orderapplication.ui.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.config.LegacyMarketAppConfiguration
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.MarketCheckoutSession
import com.thinking.orderapplication.domain.auth.InactiveMarketCheckoutSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.AddressRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.MarketCheckoutScope
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.PaymentStatus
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
    configuration: AppConfiguration = LegacyMarketAppConfiguration,
    private val checkoutSession: MarketCheckoutSession = InactiveMarketCheckoutSession,
) : ViewModel() {
    // Freeze the channel for this checkout ViewModel's entire lifetime.
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val groupedMarket = configuration.marketBasketEnabled && channel == OrderChannel.MARKET
    private val marketScope = if (groupedMarket) {
        val store = savedStateHandle.get<Long>(MarketCheckoutScope.STORE_ARGUMENT)
        val cart = savedStateHandle.get<Long>(MarketCheckoutScope.CART_ARGUMENT)
        if (store != null && store > 0 && cart != null && cart > 0) MarketCheckoutScope(store, cart) else null
    } else null
    private val sandboxCheckout = supplyTaxQa || groupedMarket && configuration.marketBasketSandbox
    private val restoredPaymentMethod = savedStateHandle.get<String>(PAYMENT_METHOD_KEY)
        ?.let { runCatching { PaymentMethod.valueOf(it) }.getOrNull() }
        ?.takeIf { if (sandboxCheckout) it != PaymentMethod.RAZORPAY else it != PaymentMethod.SANDBOX }
        ?: if (sandboxCheckout) PaymentMethod.SANDBOX else PaymentMethod.RAZORPAY
    private val _uiState = MutableStateFlow(CheckoutUiState(
        supplyTaxQa = sandboxCheckout,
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
        if (groupedMarket && (marketScope == null ||
                savedStateHandle.get<String>(MarketCheckoutScope.SESSION_ARGUMENT) != current.id)) {
            _uiState.update { it.copy(isLoading = false, loadError = "Open checkout from your MARKET store cart.") }
            return@async null
        }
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
                _uiState.update { it.copy(existingOrderId = id, existingPaymentMethod = method,
                    existingOrderCanResume = savedStateHandle.get<Boolean>(CAN_RESUME_KEY) ?: true) }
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
        if (marketScope != null && (_uiState.value.existingOrderId != null || _uiState.value.isPlacingOrder)) return
        val addressId = _uiState.value.selectedAddressId ?: return
        if (!addressIsCurrent(addressId) || _uiState.value.cart?.items.isNullOrEmpty()) return
        val generation = ++previewGeneration
        val requestState = _uiState.value
        _uiState.update { it.copy(isPreviewLoading = true, previewError = null) }
        launchForSession { session ->
            val requestedCoupon = requestState.activeCouponCode
            val result = if (marketScope != null) {
                orderRepository.previewMarket(marketScope, addressId, requestState.deliveryInstructions,
                    requestedCoupon, requestState.selectedPaymentMethod)
            } else {
                orderRepository.preview(channel, addressId, requestState.deliveryInstructions,
                    requestedCoupon, requestState.selectedPaymentMethod)
            }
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
        if (groupedMarket && marketScope == null) {
            _uiState.update { it.copy(isLoading = false, loadError = "Open checkout from your MARKET store cart.") }
            return
        }
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        launchForSession { session ->
            if (marketScope != null && recoverMarketOrder(session, marketScope)) return@launchForSession
            if (!restoreExistingOrder(session)) return@launchForSession
            if (marketScope != null && _uiState.value.existingOrderId != null) {
                accountSession.publishIfCurrent(session) { _uiState.update { it.copy(isLoading = false) } }
                return@launchForSession
            }
            val result = loadCartForCheckout()
            if (marketScope != null && result is ApiResult.Error && result.code == MISSING_MARKET_CART &&
                checkoutSession.marketCheckout(session) == marketScope) {
                // Cart removal and receipt creation commit together. Read the receipt after observing the missing cart.
                if (recoverMarketOrder(session, marketScope)) return@launchForSession
                checkoutSession.clearMarketCheckout(session, marketScope)
            }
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

    private suspend fun loadCartForCheckout(): ApiResult<Cart> = when (val result = cartRepository.getCart(channel)) {
        is ApiResult.Error -> result
        is ApiResult.Success -> if (marketScope == null) result else {
            val selected = result.data.marketGroups?.singleOrNull { it.scope == marketScope }
            if (selected != null) ApiResult.Success(selected.cart)
            else ApiResult.Error("This store cart changed. Return to the MARKET basket.", 404, MISSING_MARKET_CART)
        }
    }

    private suspend fun recoverMarketOrder(session: SessionGeneration, scope: MarketCheckoutScope): Boolean {
        val pending = checkoutSession.marketCheckout(session) ?: return false
        if (pending != scope) {
            accountSession.publishIfCurrent(session) {
                _uiState.update { it.copy(isLoading = false, isPlacingOrder = false,
                    loadError = "Resume the pending store checkout from your MARKET basket.") }
            }
            return true
        }
        return when (val receipt = orderRepository.marketCheckoutReceipt(scope)) {
            is ApiResult.Success -> {
                presentOrder(session, receipt.data, newOrderCreated = false)
                true
            }
            is ApiResult.Error -> {
                if (receipt.statusCode == 404) false else {
                    accountSession.publishIfCurrent(session) {
                        _uiState.update { it.copy(isLoading = false, isPlacingOrder = false, loadError = receipt.message) }
                    }
                    true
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
            val instructions = state.deliveryInstructions.trim().takeIf(String::isNotEmpty)
            val result = if (marketScope != null) {
                if (recoverMarketOrder(session, marketScope)) return@launchForSession
                val quote = preview.quoteVersion
                if (quote.isNullOrBlank() || !checkoutSession.beginMarketCheckout(session, marketScope)) {
                    accountSession.publishIfCurrent(session) {
                        _uiState.update { it.copy(isPlacingOrder = false, submissionError =
                            if (quote.isNullOrBlank()) "Refresh the store quote before placing the order."
                            else "Resume your pending payment before another store checkout.") }
                    }
                    return@launchForSession
                }
                orderRepository.checkoutMarket(marketScope, addressId, instructions,
                    preview.priceBreakdown.payableAmount, state.selectedPaymentMethod, state.activeCouponCode, quote)
            } else {
                orderRepository.checkout(channel, addressId, instructions, preview.priceBreakdown.payableAmount,
                    state.selectedPaymentMethod, state.activeCouponCode, preview.quoteVersion)
            }
            when (result) {
                is ApiResult.Success -> presentOrder(session, result.data, newOrderCreated = true)
                is ApiResult.Error -> {
                    if (!accountSession.publishIfCurrent(session) {}) return@launchForSession
                    if (marketScope != null && recoverMarketOrder(session, marketScope)) return@launchForSession
                    val refreshQuote = result.statusCode in setOf(400, 404, 409) ||
                        (marketScope != null && result.statusCode == 422)
                    if (marketScope != null && refreshQuote) checkoutSession.clearMarketCheckout(session, marketScope)
                    val refreshedCart = if (refreshQuote) {
                        when (val cartResult = loadCartForCheckout()) {
                            is ApiResult.Success -> cartResult.data
                            is ApiResult.Error -> if (marketScope == null) state.cart else null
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

    private suspend fun presentOrder(session: SessionGeneration, order: Order, newOrderCreated: Boolean) {
        val method = order.paymentMethod ?: _uiState.value.selectedPaymentMethod
        val resume = order.mappedStatus != OrderStatus.CANCELLED &&
            order.paymentStatus !in setOf(PaymentStatus.SUCCESS, PaymentStatus.REFUND_PENDING,
                PaymentStatus.REFUNDED, PaymentStatus.REFUND_FAILED)
        if (marketScope != null) {
            checkoutSession.bindMarketOrder(session, marketScope, order.id)
            if (!resume || method == PaymentMethod.CASH_ON_DELIVERY) {
                checkoutSession.clearMarketCheckout(session, marketScope)
            }
        }
        val navigate = newOrderCreated && (marketScope == null || resume || method == PaymentMethod.CASH_ON_DELIVERY)
        val saved = accountSession.publishIfCurrent(session) {
            savedStateHandle[EXISTING_ORDER_KEY] = order.id
            savedStateHandle[EXISTING_PAYMENT_METHOD_KEY] = method.name
            savedStateHandle[NAVIGATION_PENDING_KEY] = navigate
            savedStateHandle[CAN_RESUME_KEY] = marketScope == null || resume
        }
        if (!saved) return
        val refreshedCart = (loadCartForCheckout() as? ApiResult.Success)?.data
        accountSession.publishIfCurrent(session) {
            _uiState.update { it.copy(isLoading = false, isPlacingOrder = false, loadError = null,
                cart = refreshedCart, createdOrder = order, existingOrderId = order.id, existingPaymentMethod = method,
                existingOrderCanResume = marketScope == null || resume) }
            if (navigate) _navigationEvent.value = CheckoutNavigationEvent(order.id, method, newOrderCreatedInProcess = true)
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
            if (_uiState.value.existingOrderId == orderId && _uiState.value.existingOrderCanResume) navigate(orderId)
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
        private const val CAN_RESUME_KEY = "checkoutExistingOrderCanResume"
        private const val MISSING_MARKET_CART = "MARKET_STORE_CART_MISSING"
    }
}
