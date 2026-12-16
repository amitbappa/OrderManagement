package com.thinking.orderapplication.ui.order.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.ui.order.OrderRouteSession
import kotlinx.coroutines.Job
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.PaymentRepository
import com.thinking.orderapplication.domain.repository.SupportRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.StoreFulfillmentStatus
import com.thinking.orderapplication.domain.model.SupportIssueType
import java.math.BigDecimal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class OrderDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
    private val paymentRepository: PaymentRepository,
    private val supportRepository: SupportRepository = NoSupportRepository,
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
    accountSession: AccountSession,
    registry: AccountScopedStateRegistry,
) : ViewModel() {
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val orderId: Long = checkNotNull(savedStateHandle[ORDER_ID_KEY])
    private val _uiState = MutableStateFlow(OrderDetailsUiState())
    val uiState: StateFlow<OrderDetailsUiState> = _uiState.asStateFlow()

    private val session = OrderRouteSession(viewModelScope, accountSession, registry, savedStateHandle, clear = {
        _uiState.value = OrderDetailsUiState()
    })
    private var read: Job? = null

    init {
        loadOrder()
    }

    fun loadOrder() {
        if (_uiState.value.isCancelling) return
        read?.cancel()
        read = session.launch { generation ->
            if (!update(generation) { it.withoutRelatedData().copy(isLoading = true, errorMessage = null, statusCode = null) }) return@launch
            when (val result = orderRepository.getOrderDetails(orderId, channel)) {
                is ApiResult.Success -> if (result.data.belongsToRoute()) {
                    if (update(generation) { it.copy(isLoading = false, order = result.data) }) {
                        loadRelatedData(generation, result.data)
                    }
                } else {
                    showLoadError(generation, ApiResult.Error("This order is not available.", 404))
                }
                is ApiResult.Error -> showLoadError(generation, result)
            }
        }
    }

    private suspend fun showLoadError(generation: SessionGeneration, error: ApiResult.Error) {
        update(generation) { it.copy(isLoading = false, order = null, errorMessage = error.message, statusCode = error.statusCode) }
    }

    private fun Order.belongsToRoute(): Boolean = id == orderId &&
        (orderChannel == channel || (orderChannel == OrderChannel.UNKNOWN && rawOrderChannel == null))

    private suspend fun loadRelatedData(generation: SessionGeneration, order: Order) {
        val history = orderRepository.getOrderHistory(orderId, channel)
        if (!update(generation) { it.copy(history = (history as? ApiResult.Success)?.data.orEmpty()) }) return

        val tracking = (orderRepository.getTracking(orderId, channel) as? ApiResult.Success)?.data
            ?.takeIf { it.orderId == orderId }
        if (!update(generation) {
                it.copy(tracking = tracking, trackingMessage = if (tracking == null) "Tracking is unavailable for this order." else null)
            }
        ) return

        val payment = paymentRepository.getForOrder(orderId)
        if (!update(generation) {
                when (payment) {
                    is ApiResult.Success -> it.copy(payment = payment.data.takeIf { p -> p.orderId == orderId })
                    is ApiResult.Error -> if (payment.statusCode == 404) it else it.copy(operationMessage = payment.message)
                }
            }
        ) return

        if (order.taxName == "Supply tax") {
            val refunds = orderRepository.getSupplyRefunds(orderId)
            if (!update(generation) {
                    when (refunds) {
                        is ApiResult.Success -> it.copy(supplyRefunds = refunds.data, supplyRefundMessage = null)
                        is ApiResult.Error -> it.copy(supplyRefunds = null, supplyRefundMessage = "Refund details could not be loaded.")
                    }
                }
            ) return
        }
        loadSupportCases(generation)
    }

    private suspend fun loadSupportCases(generation: SessionGeneration) {
        if (!update(generation) { it.copy(supportLoading = true) }) return
        when (val result = supportRepository.forOrder(orderId)) {
            is ApiResult.Success -> update(generation) {
                it.copy(supportLoading = false, supportCases = result.data.filter { case -> case.orderId == orderId })
            }
            is ApiResult.Error -> update(generation) { it.copy(supportLoading = false, supportMessage = result.message) }
        }
    }

    fun reportIssue(type: SupportIssueType, itemId: Long?, description: String, requestedAmount: BigDecimal?) {
        if (description.isBlank()) return
        submitSupport(action = { supportRepository.create(orderId, type, itemId, description, requestedAmount) },
            success = { "Support case ${it.caseNumber} submitted." })
    }

    fun cancelIssue(issueId: Long) {
        submitSupport(issueId, action = { supportRepository.cancel(issueId) }, success = { "Support case cancelled." })
    }

    private fun submitSupport(
        issueId: Long? = null,
        action: suspend () -> ApiResult<com.thinking.orderapplication.domain.model.SupportCase>,
        success: (com.thinking.orderapplication.domain.model.SupportCase) -> String,
    ) {
        session.launch { generation ->
            var eligible = false
            if (!update(generation) { state ->
                    eligible = !state.supportSubmitting && state.order?.id == orderId &&
                        (issueId == null || state.supportCases.any {
                            it.id == issueId && it.orderId == orderId &&
                                it.status == com.thinking.orderapplication.domain.model.SupportIssueStatus.OPEN
                        })
                    if (eligible) state.copy(supportSubmitting = true, supportMessage = null) else state
                } || !eligible
            ) return@launch
            val result = action()
            val issue = (result as? ApiResult.Success)?.data?.takeIf { it.orderId == orderId && (issueId == null || it.id == issueId) }
            if (update(generation) {
                    it.copy(supportSubmitting = false, supportMessage = issue?.let(success)
                        ?: (result as? ApiResult.Error)?.message ?: "This support case is not available.")
                } && issue != null
            ) loadSupportCases(generation)
        }
    }

    fun cancelOrder() {
        session.launch { generation ->
            var eligible = false
            if (!update(generation) { state ->
                    val order = state.order
                    eligible = !state.isCancelling && order != null && order.belongsToRoute() &&
                        order.mappedStatus in setOf(OrderStatus.CREATED, OrderStatus.CONFIRMED) &&
                        order.storeFulfillmentStatus in setOf(StoreFulfillmentStatus.LEGACY_UNTRACKED, StoreFulfillmentStatus.PENDING_ACCEPTANCE)
                    if (eligible) state.copy(isCancelling = true, isLoading = false, operationMessage = null) else state
                } || !eligible
            ) return@launch
            read?.cancel()
            val result = orderRepository.cancelOrder(orderId, channel)
            val cancelled = (result as? ApiResult.Success)?.data?.takeIf { it.belongsToRoute() }
            if (cancelled == null) {
                update(generation) {
                    it.copy(isCancelling = false, operationMessage = (result as? ApiResult.Error)?.message ?: "This order is not available.")
                }
            } else {
                if (update(generation) {
                        it.withoutRelatedData().copy(order = cancelled, isCancelling = false, operationMessage = "Order cancelled.")
                    }
                ) read = session.launch { loadRelatedData(it, cancelled) }
            }
        }
    }

    fun refreshTracking() = loadOrder()

    fun navigate(action: () -> Unit) {
        session.launch { generation ->
            session.publish(generation) {
                if (_uiState.value.order?.belongsToRoute() == true) action()
            }
        }
    }

    private suspend fun update(generation: SessionGeneration, transform: (OrderDetailsUiState) -> OrderDetailsUiState): Boolean =
        session.publish(generation) { _uiState.update(transform) }

    private fun OrderDetailsUiState.withoutRelatedData() = copy(
        history = emptyList(), tracking = null, trackingMessage = null, payment = null,
        supplyRefunds = null, supplyRefundMessage = null, supportCases = emptyList(),
        supportMessage = null, supportLoading = false,
    )

    companion object {
        const val ORDER_ID_KEY = "orderId"
    }
}

private object NoSupportRepository : SupportRepository {
    override suspend fun forOrder(orderId: Long) = ApiResult.Success(emptyList<com.thinking.orderapplication.domain.model.SupportCase>())
    override suspend fun get(issueId: Long) = ApiResult.Error("Support is unavailable.")
    override suspend fun mine(page: Int, size: Int) = ApiResult.Success(emptyList<com.thinking.orderapplication.domain.model.SupportCase>())
    override suspend fun create(orderId: Long, type: SupportIssueType, orderItemId: Long?, description: String, requestedAmount: BigDecimal?) = ApiResult.Error("Support is unavailable.")
    override suspend fun cancel(issueId: Long) = ApiResult.Error("Support is unavailable.")
}
