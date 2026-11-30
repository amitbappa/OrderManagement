package com.thinking.orderapplication.ui.payment

import androidx.lifecycle.*
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.data.local.PaymentSessionStore
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.repository.*
import com.thinking.orderapplication.domain.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaymentViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val payments: PaymentRepository,
    private val orders: OrderRepository,
    private val store: PaymentSessionStore,
    private val razorpayResults: RazorpayResultRouter,
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
) : ViewModel() {
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val orderId: Long = checkNotNull(savedStateHandle[ORDER_ID_KEY])
    private val _state = MutableStateFlow(PaymentUiState())
    val state: StateFlow<PaymentUiState> = _state.asStateFlow()
    private var orderValidated = false

    init {
        viewModelScope.launch {
            razorpayResults.result.filterNotNull().collect { result ->
                razorpayResults.consume(result)
                val pending = store.current()
                val providerOrderId = when (result) {
                    is RazorpayProviderResult.Success -> result.providerOrderId
                    is RazorpayProviderResult.Failure -> result.providerOrderId
                }
                val belongsToThisPayment = pending?.orderId == orderId &&
                    pending.channel == channel &&
                    (providerOrderId.isNullOrBlank() || pending.providerOrderId == providerOrderId)
                if (!belongsToThisPayment) return@collect
                when (result) {
                    is RazorpayProviderResult.Success -> razorpaySuccess(
                        result.paymentId,
                        result.providerOrderId,
                        result.signature,
                    )
                    is RazorpayProviderResult.Failure -> {
                        razorpayFailure(result.message)
                        _state.update { it.copy(checkoutExitMessage = result.message) }
                    }
                }
            }
        }
        loadOrInitialize()
    }

    fun select(scenario: SandboxPaymentScenario) { if (!_state.value.isProcessing) _state.update { it.copy(selectedScenario = scenario) } }

    fun loadOrInitialize() {
        if (_state.value.isInitializing || _state.value.isRefreshing) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, isRefreshing = true, errorMessage = null) }
            if (!validateOrder()) return@launch
            when (val existing = payments.getForOrder(orderId)) {
                is ApiResult.Success -> accept(
                    existing.data,
                    confirmed = existing.data.status == PaymentStatus.SUCCESS,
                )
                is ApiResult.Error -> if (existing.statusCode == 404) initialize() else _state.update { it.copy(isLoading = false, isRefreshing = false, errorMessage = existing.message) }
            }
        }
    }

    private suspend fun initialize() {
        _state.update { it.copy(isInitializing = true) }
        when (val result = payments.initialize(orderId)) {
            is ApiResult.Success -> accept(result.data)
            is ApiResult.Error -> _state.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    isInitializing = false,
                    errorMessage = if (result.statusCode == 404) null else result.message,
                )
            }
        }
    }

    fun process() {
        val p = _state.value.payment ?: return
        val scenario = _state.value.selectedScenario ?: return
        if (!orderValidated || _state.value.isProcessing || p.status != PaymentStatus.PENDING) return
        _state.update { it.copy(isProcessing = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = payments.process(p.id, scenario)) {
                is ApiResult.Success -> refreshAuthoritative()
                is ApiResult.Error -> _state.update { it.copy(isProcessing = false, errorMessage = result.message) }
            }
        }
    }

    fun beginRazorpay() {
        if (_state.value.isProcessing || _state.value.razorpayCheckout != null || !shouldOfferRazorpay(_state.value.payment)) return
        viewModelScope.launch {
            _state.update { it.copy(isProcessing = true, errorMessage = null) }
            when (val result = payments.initializeRazorpay(orderId)) {
                is ApiResult.Success -> {
                    store.save(
                        result.data.paymentId,
                        orderId,
                        channel,
                        result.data.providerOrderId,
                    )
                    _state.update { it.copy(isProcessing = false, razorpayCheckout = result.data) }
                }
                is ApiResult.Error -> _state.update { it.copy(isProcessing = false, errorMessage = result.message) }
            }
        }
    }

    fun razorpaySuccess(paymentId: String, providerOrderId: String, signature: String) {
        if (_state.value.isVerifying) return
        viewModelScope.launch {
            _state.update { it.copy(isVerifying = true, errorMessage = null) }
            when (val result = payments.verifyRazorpay(orderId, paymentId, providerOrderId, signature)) {
                is ApiResult.Success -> refreshAuthoritative()
                is ApiResult.Error -> _state.update { it.copy(isVerifying = false, razorpayCheckout = null, errorMessage = result.message) }
            }
        }
    }

    fun razorpayFailure(message: String) { _state.update { it.copy(isProcessing = false, isVerifying = false, razorpayCheckout = null, errorMessage = message) } }

    fun consumeCheckoutExit() {
        _state.update { it.copy(checkoutExitMessage = null) }
    }

    fun refresh() { if (!_state.value.isProcessing) viewModelScope.launch { refreshAuthoritative() } }

    private suspend fun refreshAuthoritative() {
        _state.update { it.copy(isRefreshing = true, errorMessage = null) }
        when (val paymentResult = payments.getForOrder(orderId)) {
            is ApiResult.Success -> {
                val orderResult = orders.getOrderDetails(orderId, channel)
                val confirmed = paymentResult.data.status == PaymentStatus.SUCCESS &&
                    orderResult is ApiResult.Success
                accept(paymentResult.data, confirmed)
            }
            is ApiResult.Error -> _state.update { it.copy(isLoading = false, isProcessing = false, isRefreshing = false, isVerifying = false, razorpayCheckout = null, errorMessage = paymentResult.message) }
        }
    }

    fun retry() {
        val p = _state.value.payment ?: return
        if (!orderValidated || _state.value.isProcessing || p.status != PaymentStatus.FAILED) return
        _state.update { it.copy(isProcessing = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = payments.retry(p.id)) {
                is ApiResult.Success -> accept(result.data)
                is ApiResult.Error -> _state.update { it.copy(isProcessing = false, errorMessage = result.message) }
            }
        }
    }

    private suspend fun accept(payment: Payment, confirmed: Boolean = false) {
        if (payment.status == PaymentStatus.SUCCESS && confirmed) store.clear()
        else store.save(payment.id, payment.orderId, channel)
        _state.update { it.copy(isLoading = false, isInitializing = false, isProcessing = false, isRefreshing = false, isVerifying = false, razorpayCheckout = null, payment = payment, orderConfirmed = confirmed, errorMessage = null) }
    }

    private suspend fun validateOrder(): Boolean {
        if (orderValidated) return true
        return when (val result = orders.getOrderDetails(orderId, channel)) {
            is ApiResult.Success -> {
                orderValidated = true
                true
            }
            is ApiResult.Error -> {
                _state.update {
                    it.copy(
                        isLoading = false,
                        isInitializing = false,
                        isProcessing = false,
                        isRefreshing = false,
                        payment = null,
                        errorMessage = if (result.statusCode == 404) {
                            "This order is not available in this application."
                        } else result.message,
                    )
                }
                false
            }
        }
    }

    companion object { const val ORDER_ID_KEY = "orderId" }
}
