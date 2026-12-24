package com.thinking.orderapplication.ui.payment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.config.LegacyMarketAppConfiguration
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.local.PaymentSessionStore
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.Payment
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.PaymentStatus
import com.thinking.orderapplication.domain.model.RazorpayCheckout
import com.thinking.orderapplication.domain.model.SandboxPaymentScenario
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.PaymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val payments: PaymentRepository,
    private val orders: OrderRepository,
    private val store: PaymentSessionStore,
    private val razorpayResults: RazorpayResultRouter,
    private val accountSession: AccountSession,
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
    configuration: AppConfiguration = LegacyMarketAppConfiguration,
) : ViewModel() {
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val marketSandbox = channel == OrderChannel.MARKET && configuration.marketBasketSandbox
    private val orderId: Long = checkNotNull(savedStateHandle[ORDER_ID_KEY])
    private var expectedPaymentId = savedStateHandle.get<Long>(RECOVERED_PAYMENT_ID_KEY)?.takeIf { it > 0 }
        ?: savedStateHandle.get<Long>(VERIFIED_PAYMENT_ID_KEY)
    private val _state = MutableStateFlow(PaymentUiState(
        existingPaymentRequired = marketSandbox ||
            expectedPaymentId != null || savedStateHandle.get<Boolean>(RECOVERED_KEY) == true,
    ))
    val state: StateFlow<PaymentUiState> = _state.asStateFlow()
    private var orderValidated = false
    private var operation: Job? = null
    private var started = false

    private val routeSession = viewModelScope.async {
        val current = accountSession.currentGeneration() ?: return@async null
        val saved = savedStateHandle.get<String>(ROUTE_SESSION_KEY)
        if (saved != null && saved != current.id) return@async null
        if (accountSession.publishIfCurrent(current) { savedStateHandle[ROUTE_SESSION_KEY] = current.id }) current else null
    }

    init {
        viewModelScope.launch {
            val session = routeSession.await() ?: return@launch
            razorpayResults.result.filterNotNull().collect { result ->
                if (result.generation != session) return@collect
                val pending = store.current(session)
                val providerOrderId = result.providerOrderId
                accountSession.publishIfCurrent(session) {
                    if (pending?.orderId != orderId || pending.channel != channel) return@publishIfCurrent
                    if (!razorpayResults.consume(result)) return@publishIfCurrent
                    if (!providerOrderId.isNullOrBlank() && pending.providerOrderId != providerOrderId) return@publishIfCurrent
                    when (result) {
                        is RazorpayProviderResult.Success -> razorpaySuccess(result.paymentId, result.providerOrderId, result.signature)
                        is RazorpayProviderResult.Failure -> {
                            applyRazorpayFailure(result.message)
                            _state.update { it.copy(checkoutExitMessage = result.message) }
                        }
                    }
                }
            }
        }
    }

    fun start(allowNewPayment: Boolean = false) {
        if (started) return
        started = true
        if (!allowNewPayment) _state.update { it.copy(existingPaymentRequired = true) }
        loadOrInitialize(allowNewPayment)
    }

    private fun launchOperation(waitForCurrent: Boolean = false, action: suspend (SessionGeneration) -> Unit) {
        val previous = operation
        if (!waitForCurrent && previous?.isActive == true) return
        operation = viewModelScope.launch {
            previous?.join()
            val session = routeSession.await() ?: return@launch
            if (accountSession.publishIfCurrent(session) {}) withContext(session) { action(session) }
        }
    }

    private suspend fun update(session: SessionGeneration, transform: (PaymentUiState) -> PaymentUiState): Boolean =
        accountSession.publishIfCurrent(session) { _state.update(transform) }

    fun select(scenario: SandboxPaymentScenario) {
        if (!_state.value.isProcessing) _state.update { it.copy(selectedScenario = scenario) }
    }

    private fun loadOrInitialize(allowNewPayment: Boolean) = launchOperation { session ->
        if (!update(session) { it.copy(isLoading = true, isRefreshing = true, errorMessage = null) }) return@launchOperation
        if (!validateOrder(session)) return@launchOperation
        val storedPayment = store.current(session)?.takeIf { it.orderId == orderId && it.channel == channel }
        if (!accountSession.publishIfCurrent(session) {
                if (expectedPaymentId == null && storedPayment != null) {
                    expectedPaymentId = storedPayment.paymentId
                    savedStateHandle[VERIFIED_PAYMENT_ID_KEY] = storedPayment.paymentId
                    _state.update { it.copy(existingPaymentRequired = true) }
                }
            }
        ) return@launchOperation
        when (val existing = payments.getForOrder(orderId)) {
            is ApiResult.Success -> accept(session, existing.data, confirmed = existing.data.status == PaymentStatus.SUCCESS)
            is ApiResult.Error -> if (allowNewPayment && existing.statusCode == 404 && !_state.value.existingPaymentRequired) {
                initialize(session)
            } else {
                finishWithError(session, existing.message)
            }
        }
    }

    private suspend fun initialize(session: SessionGeneration) {
        if (!update(session) { it.copy(isInitializing = true) }) return
        when (val result = payments.initialize(orderId)) {
            is ApiResult.Success -> accept(session, result.data)
            is ApiResult.Error -> finishWithError(session, result.message.takeUnless { result.statusCode == 404 })
        }
    }

    fun process() {
        val payment = _state.value.payment ?: return
        val scenario = _state.value.selectedScenario ?: return
        if (!orderValidated || _state.value.isProcessing || payment.status != PaymentStatus.PENDING) return
        launchOperation { session ->
            if (!update(session) { it.copy(isProcessing = true, errorMessage = null) }) return@launchOperation
            val result = if (marketSandbox && payment.method == PaymentMethod.SANDBOX) {
                payments.processSyntheticSupply(payment.id, scenario)
            } else payments.process(payment.id, scenario)
            when (result) {
                is ApiResult.Success -> refreshAuthoritative(session)
                is ApiResult.Error -> finishWithError(session, result.message)
            }
        }
    }

    fun beginRazorpay() {
        if (_state.value.existingPaymentRequired && _state.value.payment == null) return
        if (_state.value.isProcessing || _state.value.razorpayCheckout != null || !shouldOfferRazorpay(_state.value.payment)) return
        launchOperation { session ->
            if (!update(session) { it.copy(isProcessing = true, errorMessage = null) }) return@launchOperation
            when (val result = payments.initializeRazorpay(orderId)) {
                is ApiResult.Success -> {
                    store.save(session, result.data.paymentId, orderId, channel, result.data.providerOrderId)
                    update(session) { it.copy(isProcessing = false, razorpayCheckout = result.data) }
                }
                is ApiResult.Error -> finishWithError(session, result.message)
            }
        }
    }

    fun razorpaySuccess(paymentId: String, providerOrderId: String, signature: String) {
        if (_state.value.isVerifying) return
        _state.update { it.copy(isVerifying = true) }
        launchOperation(waitForCurrent = true) { session ->
            if (!update(session) { it.copy(isVerifying = true, errorMessage = null) }) return@launchOperation
            when (val result = payments.verifyRazorpay(orderId, paymentId, providerOrderId, signature)) {
                is ApiResult.Success -> refreshAuthoritative(session)
                is ApiResult.Error -> finishWithError(session, result.message)
            }
        }
    }

    fun razorpayFailure(message: String) {
        viewModelScope.launch { withCurrentRoute { applyRazorpayFailure(message) } }
    }

    private fun applyRazorpayFailure(message: String) {
        _state.update { it.copy(isProcessing = false, isVerifying = false, razorpayCheckout = null, errorMessage = message) }
    }

    suspend fun withCurrentRoute(action: (SessionGeneration) -> Unit) {
        val session = routeSession.await() ?: return
        accountSession.publishIfCurrent(session) { action(session) }
    }

    suspend fun acknowledgeVisibleFailure(payment: Payment?) {
        val failure = payment?.failureAcknowledgment() ?: return
        val session = routeSession.await() ?: return
        if (_state.value.payment != payment || _state.value.isProcessing || !orderValidated) return
        store.acknowledgeFailure(session, payment.id, orderId, channel, failure)
    }

    fun consumeCheckoutExit() {
        _state.update { it.copy(checkoutExitMessage = null) }
    }

    fun refresh() = launchOperation { session ->
        if (validateOrder(session)) refreshAuthoritative(session)
    }

    private suspend fun refreshAuthoritative(session: SessionGeneration) {
        if (!update(session) { it.copy(isRefreshing = true, errorMessage = null) }) return
        when (val result = payments.getForOrder(orderId)) {
            is ApiResult.Success -> {
                if (!accountSession.publishIfCurrent(session) {}) return
                val order = orders.getOrderDetails(orderId, channel)
                if (order is ApiResult.Success && !order.data.matchesRoute()) {
                    rejectOrder(session)
                    return
                }
                accept(session, result.data, confirmed = result.data.status == PaymentStatus.SUCCESS && order is ApiResult.Success)
            }
            is ApiResult.Error -> finishWithError(session, result.message)
        }
    }

    fun retry() {
        val payment = _state.value.payment ?: return
        if (!orderValidated || _state.value.isProcessing || payment.status != PaymentStatus.FAILED) return
        launchOperation { session ->
            if (!update(session) { it.copy(isProcessing = true, errorMessage = null) }) return@launchOperation
            val result = if (marketSandbox && payment.method == PaymentMethod.SANDBOX) {
                payments.retrySyntheticSupply(payment.id)
            } else payments.retry(payment.id)
            when (result) {
                is ApiResult.Success -> accept(session, result.data, newAttempt = true)
                is ApiResult.Error -> finishWithError(session, result.message)
            }
        }
    }

    private suspend fun accept(
        session: SessionGeneration,
        payment: Payment,
        confirmed: Boolean = false,
        newAttempt: Boolean = false,
    ) {
        if (payment.orderId != orderId || (expectedPaymentId != null && expectedPaymentId != payment.id)) {
            update(session) {
                it.settled().copy(payment = null, orderConfirmed = false, errorMessage = "This payment is not available for the order.")
            }
            return
        }
        if (payment.status == PaymentStatus.SUCCESS && confirmed) store.clear(session, payment.id, orderId, channel)
        else store.save(
            session, payment.id, orderId, channel,
            verifiedFailure = payment.failureAcknowledgment().takeUnless { newAttempt },
        )
        accountSession.publishIfCurrent(session) {
            expectedPaymentId = payment.id
            savedStateHandle[VERIFIED_PAYMENT_ID_KEY] = payment.id
            _state.update {
                it.settled().copy(payment = payment, orderConfirmed = confirmed, errorMessage = null, existingPaymentRequired = true)
            }
        }
    }

    private suspend fun finishWithError(session: SessionGeneration, message: String?) {
        update(session) { it.settled().copy(errorMessage = message) }
    }

    private fun PaymentUiState.settled() = copy(
        isLoading = false, isInitializing = false, isProcessing = false,
        isRefreshing = false, isVerifying = false, razorpayCheckout = null,
    )

    private suspend fun validateOrder(session: SessionGeneration): Boolean {
        if (orderValidated) return true
        return when (val result = orders.getOrderDetails(orderId, channel)) {
            is ApiResult.Success -> if (result.data.matchesRoute()) {
                accountSession.publishIfCurrent(session) {
                    orderValidated = true
                    if (result.data.paymentStatus != null) _state.update { it.copy(existingPaymentRequired = true) }
                }
            } else {
                rejectOrder(session)
                false
            }
            is ApiResult.Error -> {
                update(session) {
                    it.settled().copy(
                        payment = null,
                        errorMessage = if (result.statusCode == 404) "This order is not available in this application."
                            else result.message,
                    )
                }
                false
            }
        }
    }

    private fun Order.matchesRoute() = id == orderId &&
        (orderChannel == OrderChannel.UNKNOWN || orderChannel == channel)

    private suspend fun rejectOrder(session: SessionGeneration) {
        update(session) {
            it.settled().copy(
                payment = null, orderConfirmed = false, errorMessage = "This order is not available in this application.",
            )
        }
    }

    companion object {
        const val ORDER_ID_KEY = "orderId"
        const val RECOVERED_KEY = "recovered"
        const val RECOVERED_PAYMENT_ID_KEY = "recoveredPaymentId"
        private const val ROUTE_SESSION_KEY = "paymentSessionGeneration"
        private const val VERIFIED_PAYMENT_ID_KEY = "verifiedPaymentId"
    }
}
