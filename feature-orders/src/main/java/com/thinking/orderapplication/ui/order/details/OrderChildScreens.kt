package com.thinking.orderapplication.ui.order.details

import androidx.compose.foundation.layout.Arrangement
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
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.SupportCase
import com.thinking.orderapplication.domain.model.SupportIssueType
import com.thinking.orderapplication.domain.model.SupportRefund
import com.thinking.orderapplication.domain.repository.SupportRepository
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.common.formatPrice
import com.thinking.orderapplication.ui.common.paymentMethodLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Composable
fun OrderTrackingRoute(
    onBack: () -> Unit,
    viewModel: OrderDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ChildScaffold("Tracking", onBack) {
        when {
            state.isLoading -> Loading()
            state.order == null -> ChildError(state.errorMessage, viewModel::loadOrder)
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(state.order!!.orderNumber, style = MaterialTheme.typography.titleLarge)
                state.tracking?.let { tracking ->
                    Text("Carrier: ${tracking.carrier ?: "Not available"}")
                    Text("Tracking number: ${tracking.trackingNumber ?: "Not available"}")
                    tracking.shippedAt?.let { Text("Shipped: $it") }
                    tracking.deliveredAt?.let { Text("Delivered: $it") }
                } ?: Text(state.trackingMessage ?: "Tracking is not available yet.")
                if (state.history.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Order timeline", style = MaterialTheme.typography.titleLarge)
                    state.history.forEach { entry ->
                        Text("${entry.status.name.replace('_', ' ')} · ${entry.createdAt ?: "Time unavailable"}")
                    }
                }
                Button(onClick = viewModel::refreshTracking, modifier = Modifier.fillMaxWidth()) {
                    Text("Refresh tracking")
                }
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
) : ViewModel() {
    private val orderId = checkNotNull(savedStateHandle.get<Long>(ORDER_ID_KEY))
    private val _state = MutableStateFlow(IssueDraftUiState(
        type = savedStateHandle.get<String>(TYPE_KEY)?.let {
            runCatching { SupportIssueType.valueOf(it) }.getOrNull()
        } ?: SupportIssueType.MISSING_ITEM,
        itemId = savedStateHandle[ITEM_KEY],
        description = savedStateHandle[DESCRIPTION_KEY] ?: "",
        requestedAmount = savedStateHandle[REQUESTED_KEY] ?: "",
    ))
    val state: StateFlow<IssueDraftUiState> = _state.asStateFlow()

    fun selectType(value: SupportIssueType) {
        val item = if (value.isItemIssue()) _state.value.itemId else null
        savedStateHandle[TYPE_KEY] = value.name
        savedStateHandle[ITEM_KEY] = item
        _state.update { it.copy(type = value, itemId = item, errorMessage = null) }
    }

    fun selectItem(value: Long) {
        savedStateHandle[ITEM_KEY] = value
        _state.update { it.copy(itemId = value, errorMessage = null) }
    }

    fun updateDescription(value: String) {
        if (value.length > 2000) return
        savedStateHandle[DESCRIPTION_KEY] = value
        _state.update { it.copy(description = value, errorMessage = null) }
    }

    fun updateRequestedAmount(value: String) {
        val normalized = value.filter { it.isDigit() || it == '.' }.take(20)
        savedStateHandle[REQUESTED_KEY] = normalized
        _state.update { it.copy(requestedAmount = normalized, errorMessage = null) }
    }

    fun submit() {
        val state = _state.value
        if (state.isSubmitting || state.description.isBlank()) return
        if (state.type.isItemIssue() && state.itemId == null) {
            _state.update { it.copy(errorMessage = "Select the affected item.") }
            return
        }
        val amount = state.requestedAmount.toBigDecimalOrNull()
        if (state.requestedAmount.isNotBlank() && amount?.signum() != 1) {
            _state.update { it.copy(errorMessage = "Requested amount must be greater than zero.") }
            return
        }
        _state.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = support.create(orderId, state.type, state.itemId, state.description, amount)) {
                is ApiResult.Success -> _state.update { it.copy(isSubmitting = false, createdIssueId = result.data.id) }
                is ApiResult.Error -> _state.update { it.copy(isSubmitting = false, errorMessage = result.message) }
            }
        }
    }

    fun consumeCreatedIssue() {
        _state.update { it.copy(createdIssueId = null) }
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
        draft.createdIssueId?.let {
            onCreated(it)
            draftViewModel.consumeCreatedIssue()
        }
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
            onClick = viewModel::submit,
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
) : ViewModel() {
    private val issueId = checkNotNull(savedStateHandle.get<Long>(ISSUE_ID_KEY))
    private val _state = MutableStateFlow(IssueDetailsUiState())
    val state: StateFlow<IssueDetailsUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = IssueDetailsUiState(isLoading = true)
            when (val result = support.get(issueId)) {
                is ApiResult.Success -> _state.value = IssueDetailsUiState(isLoading = false, issue = result.data)
                is ApiResult.Error -> _state.value = IssueDetailsUiState(isLoading = false, errorMessage = result.message)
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
            else -> IssueDetailsContent(state.issue!!, onRefund)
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

@HiltViewModel
class RefundDetailsViewModel @Inject constructor(
    private val support: SupportRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val refundId = checkNotNull(savedStateHandle.get<Long>(REFUND_ID_KEY))
    private val _state = MutableStateFlow(RefundDetailsUiState())
    val state: StateFlow<RefundDetailsUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = RefundDetailsUiState(isLoading = true)
            for (page in 0 until MAX_PAGES) {
                when (val result = support.mine(page, PAGE_SIZE)) {
                    is ApiResult.Error -> {
                        _state.value = RefundDetailsUiState(isLoading = false, errorMessage = result.message)
                        return@launch
                    }
                    is ApiResult.Success -> {
                        result.data.forEach { issue ->
                            issue.refunds.firstOrNull { it.id == refundId }?.let { refund ->
                                _state.value = RefundDetailsUiState(isLoading = false, refund = refund, issue = issue)
                                return@launch
                            }
                        }
                        if (result.data.size < PAGE_SIZE) break
                    }
                }
            }
            _state.value = RefundDetailsUiState(isLoading = false, errorMessage = "This refund is not available.")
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
private fun ChildScaffold(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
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
private fun ChildError(message: String?, retry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ErrorContent(message ?: "This information could not be loaded.")
        Button(onClick = retry, modifier = Modifier.padding(top = 16.dp)) { Text("Retry") }
    }
}

private fun SupportIssueType.isItemIssue(): Boolean = this in setOf(
    SupportIssueType.MISSING_ITEM,
    SupportIssueType.WRONG_ITEM,
    SupportIssueType.DAMAGED_ITEM,
    SupportIssueType.QUALITY_ISSUE,
    SupportIssueType.QUANTITY_ISSUE,
)
