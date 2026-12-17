package com.thinking.orderapplication.ui.order.details

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.ui.order.OrderRouteSession
import kotlinx.coroutines.Job
import com.thinking.orderapplication.domain.model.SupportCase
import com.thinking.orderapplication.domain.model.SupportIssueType
import com.thinking.orderapplication.domain.model.SupportRefund
import com.thinking.orderapplication.domain.repository.SupportRepository
import com.thinking.orderapplication.ui.common.BazaarillaBackAction
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme
import androidx.compose.ui.semantics.semantics
import com.thinking.orderapplication.ui.common.formatPrice
import com.thinking.orderapplication.ui.common.paymentMethodLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Composable
fun OrderTrackingRoute(
    onBack: () -> Unit,
    bazaarilla: Boolean = false,
    viewModel: OrderDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    OrderTrackingScreen(state, onBack, viewModel::refreshTracking, bazaarilla)
}

@Composable
internal fun OrderTrackingScreen(
    state: OrderDetailsUiState,
    onBack: () -> Unit,
    refresh: () -> Unit,
    bazaarilla: Boolean = false,
) = BazaarillaTheme(enabled = bazaarilla) {
    ChildScaffold("Tracking", onBack, styled = bazaarilla) {
        val order = state.order
        when {
            state.isLoading -> Loading()
            order == null -> ChildError(state.errorMessage, refresh, styled = bazaarilla)
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(if (bazaarilla) BazaarillaDesign.screenInset else 20.dp),
                verticalArrangement = Arrangement.spacedBy(if (bazaarilla) BazaarillaDesign.spacingMedium else 10.dp),
            ) {
                OrderJourneyGroup(bazaarilla, container = orderIdentitySurface(order.orderChannel)) {
                    OrderJourneyHeading(order.orderNumber)
                    val tracking = state.tracking
                    if (tracking != null) {
                        Text("Carrier: ${tracking.carrier ?: "Not available"}")
                        Text("Tracking number: ${tracking.trackingNumber ?: "Not available"}")
                        tracking.shippedAt?.let { Text("Shipped: $it") }
                        tracking.deliveredAt?.let { Text("Delivered: $it") }
                    } else {
                        Text(state.trackingMessage ?: "Tracking is not available yet.")
                    }
                }
                if (state.history.isNotEmpty()) {
                    if (!bazaarilla) HorizontalDivider()
                    OrderJourneyGroup(bazaarilla) {
                        OrderJourneyHeading("Order timeline")
                        state.history.forEach { entry ->
                            val status = entry.status.name.replace('_', ' ')
                            val timestamp = entry.createdAt ?: "Time unavailable"
                            if (bazaarilla) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                                    horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
                                ) {
                                    Box(Modifier.padding(top = 6.dp).size(10.dp).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape))
                                    Column(Modifier.weight(1f)) {
                                        Text(status)
                                        Text(timestamp, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            } else Text("$status · $timestamp")
                        }
                    }
                }
                if (bazaarilla) BazaarillaPrimaryButton(refresh, Modifier.fillMaxWidth()) { Text("Refresh tracking") }
                else Button(onClick = refresh, modifier = Modifier.fillMaxWidth()) { Text("Refresh tracking") }
            }
        }
    }
}

@Composable
fun OrderReceiptRoute(
    onBack: () -> Unit,
    viewModel: OrderDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ChildScaffold("Receipt", onBack) {
        when {
            state.isLoading -> Loading()
            state.order == null -> ChildError(state.errorMessage, viewModel::loadOrder)
            else -> {
                val order = state.order!!
                val price = order.priceBreakdown
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Order receipt", style = MaterialTheme.typography.headlineSmall)
                    Text("Receipt number: ${order.receiptNumber ?: "Pending"}")
                    Text("Order: ${order.orderNumber}")
                    Text("Store: ${order.storeName ?: "Unavailable"}")
                    Text("Payment method: ${order.paymentMethod?.let(::paymentMethodLabel) ?: "Pending"}")
                    Text("Items subtotal: ${(order.originalSubtotal ?: price?.itemTotal ?: order.totalAmount).formatPrice(order.currency)}")
                    order.appliedPromotion?.let { Text("Promo ${it.code}: -${it.discountAmount.formatPrice(order.currency)}") }
                    price?.let {
                        Text("Tax: ${it.tax.formatPrice(order.currency)}")
                        Text("Delivery fee: ${it.deliveryFee.formatPrice(order.currency)}")
                        Text("Platform fee: ${it.platformFee.formatPrice(order.currency)}")
                    }
                    Text(
                        "Final paid/due amount: ${(price?.payableAmount ?: order.totalAmount).formatPrice(order.currency)}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        }
    }
}

data class IssueDraftUiState(
    val type: SupportIssueType = SupportIssueType.MISSING_ITEM,
    val itemId: Long? = null,
    val description: String = "",
    val requestedAmount: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val createdIssueId: Long? = null,
)

@HiltViewModel
class IssueDraftViewModel @Inject constructor(
    private val support: SupportRepository,
    private val savedStateHandle: SavedStateHandle,
    accountSession: AccountSession,
    registry: AccountScopedStateRegistry,
) : ViewModel() {
    private val orderId = checkNotNull(savedStateHandle.get<Long>(ORDER_ID_KEY))
    private val _state = MutableStateFlow(IssueDraftUiState())
    val state: StateFlow<IssueDraftUiState> = _state.asStateFlow()
    private val session = OrderRouteSession(viewModelScope, accountSession, registry, savedStateHandle,
        clear = { _state.value = IssueDraftUiState() },
        restore = { owned ->
            if (owned) {
                _state.value = IssueDraftUiState(
                    type = savedStateHandle.get<String>(TYPE_KEY)?.let {
                        runCatching { SupportIssueType.valueOf(it) }.getOrNull()
                    } ?: SupportIssueType.MISSING_ITEM,
                    itemId = savedStateHandle[ITEM_KEY],
                    description = savedStateHandle[DESCRIPTION_KEY] ?: "",
                    requestedAmount = savedStateHandle[REQUESTED_KEY] ?: "",
                )
            } else {
                listOf(TYPE_KEY, ITEM_KEY, DESCRIPTION_KEY, REQUESTED_KEY).forEach { savedStateHandle.remove<Any>(it) }
            }
        },
    )

    fun selectType(value: SupportIssueType) = edit {
        it.copy(type = value, itemId = it.itemId?.takeIf { value.isItemIssue() })
    }

    fun selectItem(value: Long) = edit { it.copy(itemId = value) }

    fun updateDescription(value: String) {
        if (value.length <= 2000) edit { it.copy(description = value) }
    }

    fun updateRequestedAmount(value: String) = edit {
        it.copy(requestedAmount = value.filter { char -> char.isDigit() || char == '.' }.take(20))
    }

    private fun edit(transform: (IssueDraftUiState) -> IssueDraftUiState) {
        session.launch { generation ->
            session.publish(generation) {
                val next = transform(_state.value).copy(errorMessage = null)
                savedStateHandle[TYPE_KEY] = next.type.name
                savedStateHandle[ITEM_KEY] = next.itemId
                savedStateHandle[DESCRIPTION_KEY] = next.description
                savedStateHandle[REQUESTED_KEY] = next.requestedAmount
                _state.value = next
            }
        }
    }

    fun submit(order: Order) {
        if (order.id != orderId) return
        session.launch { generation ->
            val draft = _state.value
            if (draft.isSubmitting || draft.createdIssueId != null || draft.description.isBlank()) return@launch
            val amount = draft.requestedAmount.toBigDecimalOrNull()
            val error = when {
                draft.type.isItemIssue() && order.items.none { it.id != null && it.id == draft.itemId } -> "Select the affected item."
                draft.requestedAmount.isNotBlank() && amount?.signum() != 1 -> "Requested amount must be greater than zero."
                else -> null
            }
            if (!session.publish(generation) {
                    _state.value = draft.copy(isSubmitting = error == null, errorMessage = error)
                } || error != null
            ) return@launch
            val result = support.create(orderId, draft.type, draft.itemId, draft.description, amount)
            session.publish(generation) {
                val issueId = (result as? ApiResult.Success)?.data?.takeIf { it.orderId == orderId }?.id
                _state.update {
                    it.copy(isSubmitting = false, createdIssueId = issueId, errorMessage =
                        if (issueId != null) null else (result as? ApiResult.Error)?.message ?: "This support case is not available.")
                }
            }
        }
    }

    suspend fun navigateCreatedIssue(navigate: (Long) -> Unit) {
        session.withCurrent {
            val issueId = _state.value.createdIssueId ?: return@withCurrent
            _state.update { it.copy(createdIssueId = null) }
            navigate(issueId)
        }
    }

    private companion object {
        const val ORDER_ID_KEY = "orderId"
        const val TYPE_KEY = "issueDraftType"
        const val ITEM_KEY = "issueDraftItem"
        const val DESCRIPTION_KEY = "issueDraftDescription"
        const val REQUESTED_KEY = "issueDraftRequestedAmount"
    }
}

@Composable
fun IssueCreationRoute(
    onBack: () -> Unit,
    onCreated: (Long) -> Unit,
    orderViewModel: OrderDetailsViewModel = hiltViewModel(),
    draftViewModel: IssueDraftViewModel = hiltViewModel(),
) {
    val orderState by orderViewModel.uiState.collectAsStateWithLifecycle()
    val draft by draftViewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(draft.createdIssueId) {
        if (draft.createdIssueId != null) draftViewModel.navigateCreatedIssue(onCreated)
    }
    ChildScaffold("Report an issue", onBack) {
        when {
            orderState.isLoading -> Loading()
            orderState.order == null -> ChildError(orderState.errorMessage, orderViewModel::loadOrder)
            else -> IssueDraftContent(orderState.order!!, draft, draftViewModel)
        }
    }
}

@Composable
private fun IssueDraftContent(
    order: com.thinking.orderapplication.domain.model.Order,
    state: IssueDraftUiState,
    viewModel: IssueDraftViewModel,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(order.orderNumber, style = MaterialTheme.typography.titleLarge)
        Text("Issue type", style = MaterialTheme.typography.titleMedium)
        SupportIssueType.entries.forEach { type ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = state.type == type, onClick = { viewModel.selectType(type) })
                Text(type.name.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase))
            }
        }
        if (state.type.isItemIssue()) {
            Text("Affected item", style = MaterialTheme.typography.titleMedium)
            order.items.filter { it.id != null }.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = state.itemId == item.id, onClick = { viewModel.selectItem(requireNotNull(item.id)) })
                    Text("${item.productName} × ${item.quantity}")
                }
            }
        }
        OutlinedTextField(
            value = state.description,
            onValueChange = viewModel::updateDescription,
            label = { Text("Describe the issue") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.requestedAmount,
            onValueChange = viewModel::updateRequestedAmount,
            label = { Text("Requested refund amount (optional)") },
            modifier = Modifier.fillMaxWidth(),
        )
        state.errorMessage?.let { ErrorContent(it) }
        Button(
            onClick = { viewModel.submit(order) },
            enabled = !state.isSubmitting && state.description.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (state.isSubmitting) "Submitting…" else "Submit issue") }
    }
}

data class IssueDetailsUiState(
    val isLoading: Boolean = true,
    val issue: SupportCase? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class IssueDetailsViewModel @Inject constructor(
    private val support: SupportRepository,
    savedStateHandle: SavedStateHandle,
    accountSession: AccountSession,
    registry: AccountScopedStateRegistry,
) : ViewModel() {
    private val issueId = checkNotNull(savedStateHandle.get<Long>(ISSUE_ID_KEY))
    private val expectedOrder = savedStateHandle.get<Long>(SUPPORT_ORDER_ID)?.takeIf { it > 0L }
    private val _state = MutableStateFlow(IssueDetailsUiState())
    val state: StateFlow<IssueDetailsUiState> = _state.asStateFlow()
    private val session = OrderRouteSession(viewModelScope, accountSession, registry, savedStateHandle, clear = {
        _state.value = IssueDetailsUiState()
    })
    private var request: Job? = null

    init { load() }

    fun load() {
        request?.cancel()
        request = session.launch { generation ->
            if (!session.publish(generation) { _state.value = IssueDetailsUiState() }) return@launch
            val result = support.get(issueId)
            val issue = (result as? ApiResult.Success)?.data?.takeIf {
                it.id == issueId && (expectedOrder == null || it.orderId == expectedOrder)
            }
            session.publish(generation) {
                _state.value = IssueDetailsUiState(isLoading = false, issue = issue,
                    errorMessage = if (issue != null) null else (result as? ApiResult.Error)?.message ?: "This support case is not available.")
            }
        }
    }

    fun openRefund(refundId: Long, navigate: (Long) -> Unit) {
        session.launch { generation ->
            session.publish(generation) {
                if (_state.value.issue?.refunds?.any { it.id == refundId } == true) navigate(refundId)
            }
        }
    }

    companion object { const val ISSUE_ID_KEY = "issueId" }
}

@Composable
fun IssueDetailsRoute(
    onBack: () -> Unit,
    onRefund: (Long) -> Unit,
    viewModel: IssueDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChildScaffold("Issue details", onBack) {
        when {
            state.isLoading -> Loading()
            state.issue == null -> ChildError(state.errorMessage, viewModel::load)
            else -> IssueDetailsContent(state.issue!!) { viewModel.openRefund(it, onRefund) }
        }
    }
}

@Composable
private fun IssueDetailsContent(issue: SupportCase, onRefund: (Long) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(issue.caseNumber, style = MaterialTheme.typography.headlineSmall)
        Text(issue.issueType.name.replace('_', ' '))
        Text("Status: ${issue.status.name.replace('_', ' ')}")
        issue.itemName?.let { Text("Item: $it") }
        Text(issue.description)
        issue.storeResponse?.let { Text("Store response: $it") }
        issue.resolutionNotes?.let { Text("Resolution: $it") }
        issue.history.forEach { Text("${it.status.name.replace('_', ' ')} · ${it.note ?: "Updated"}") }
        issue.refunds.forEach { refund ->
            TextButton(onClick = { onRefund(refund.id) }) {
                Text("Refund ${refund.refundNumber} · ${refund.status.name}")
            }
        }
    }
}

data class RefundDetailsUiState(
    val isLoading: Boolean = true,
    val refund: SupportRefund? = null,
    val issue: SupportCase? = null,
    val errorMessage: String? = null,
)

const val SUPPORT_ORDER_ID = "supportOrderId"
const val REFUND_ISSUE_ID = "refundIssueId"

@HiltViewModel
class RefundDetailsViewModel @Inject constructor(
    private val support: SupportRepository,
    savedStateHandle: SavedStateHandle,
    accountSession: AccountSession,
    registry: AccountScopedStateRegistry,
) : ViewModel() {
    private val refundId = checkNotNull(savedStateHandle.get<Long>(REFUND_ID_KEY))
    private val expectedOrder = savedStateHandle.get<Long>(SUPPORT_ORDER_ID)?.takeIf { it > 0L }
    private val expectedIssue = savedStateHandle.get<Long>(REFUND_ISSUE_ID)?.takeIf { it > 0L }
    private val _state = MutableStateFlow(RefundDetailsUiState())
    val state: StateFlow<RefundDetailsUiState> = _state.asStateFlow()
    private val session = OrderRouteSession(viewModelScope, accountSession, registry, savedStateHandle, clear = {
        _state.value = RefundDetailsUiState()
    })
    private var request: Job? = null

    init { load() }

    fun load() {
        request?.cancel()
        request = session.launch { generation ->
            if (!session.publish(generation) { _state.value = RefundDetailsUiState() }) return@launch
            for (page in 0 until MAX_PAGES) {
                when (val result = support.mine(page, PAGE_SIZE)) {
                    is ApiResult.Error -> {
                        session.publish(generation) {
                            _state.value = RefundDetailsUiState(isLoading = false, errorMessage = result.message)
                        }
                        return@launch
                    }
                    is ApiResult.Success -> {
                        val issue = result.data.firstOrNull {
                            (expectedOrder == null || it.orderId == expectedOrder) &&
                                (expectedIssue == null || it.id == expectedIssue) && it.refunds.any { refund -> refund.id == refundId }
                        }
                        if (issue != null) {
                            val refund = issue.refunds.first { it.id == refundId }
                            session.publish(generation) {
                                _state.value = RefundDetailsUiState(isLoading = false, refund = refund, issue = issue)
                            }
                            return@launch
                        }
                        if (result.data.size < PAGE_SIZE || !session.publish(generation) {}) break
                    }
                }
            }
            session.publish(generation) {
                _state.value = RefundDetailsUiState(isLoading = false, errorMessage = "This refund is not available.")
            }
        }
    }

    companion object {
        const val REFUND_ID_KEY = "refundId"
        private const val PAGE_SIZE = 50
        private const val MAX_PAGES = 10
    }
}

@Composable
fun RefundDetailsRoute(
    onBack: () -> Unit,
    viewModel: RefundDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChildScaffold("Refund details", onBack) {
        when {
            state.isLoading -> Loading()
            state.refund == null -> ChildError(state.errorMessage, viewModel::load)
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val refund = state.refund!!
                Text(refund.refundNumber, style = MaterialTheme.typography.headlineSmall)
                Text("Amount: ${refund.totalAmount.formatPrice(refund.currency)}")
                Text("Status: ${refund.status.name}")
                state.issue?.let { Text("Support case: ${it.caseNumber}") }
                refund.requestedAt?.let { Text("Requested: $it") }
                refund.completedAt?.let { Text("Completed: $it") }
                refund.externalReference?.let { Text("Reference: $it") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChildScaffold(title: String, onBack: () -> Unit, styled: Boolean = false, content: @Composable () -> Unit) {
    Scaffold(topBar = {
        if (styled) BazaarillaScreenHeader(title, { BazaarillaBackAction("Back", onBack) }, reflowTitle = true, titleReflowWidth = 216.dp)
        else TopAppBar(
            title = { Text(title) },
            navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
        )
    }) { padding -> Box(Modifier.fillMaxSize().padding(padding)) { content() } }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
private fun ChildError(message: String?, retry: () -> Unit, styled: Boolean = false) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ErrorContent(message ?: "This information could not be loaded.")
        if (styled) BazaarillaPrimaryButton(retry, Modifier.padding(top = 16.dp)) { Text("Retry") }
        else Button(onClick = retry, modifier = Modifier.padding(top = 16.dp)) { Text("Retry") }
    }
}

private fun SupportIssueType.isItemIssue(): Boolean = this in setOf(
    SupportIssueType.MISSING_ITEM,
    SupportIssueType.WRONG_ITEM,
    SupportIssueType.DAMAGED_ITEM,
    SupportIssueType.QUALITY_ISSUE,
    SupportIssueType.QUANTITY_ISSUE,
)
