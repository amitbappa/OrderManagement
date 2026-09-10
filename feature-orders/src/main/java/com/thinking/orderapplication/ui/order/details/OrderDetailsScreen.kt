package com.thinking.orderapplication.ui.order.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.StoreFulfillmentStatus
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.order.formatOrderDate
import com.thinking.orderapplication.ui.order.formatOrderStatus
import com.thinking.orderapplication.ui.order.customerFulfillmentLabel
import com.thinking.orderapplication.ui.order.storeFulfillmentSteps
import com.thinking.orderapplication.ui.order.riderDeliverySteps
import com.thinking.orderapplication.ui.common.paymentMethodLabel
import com.thinking.orderapplication.ui.common.paymentStatusLabel
import com.thinking.orderapplication.ui.common.formatPrice
import com.thinking.orderapplication.domain.model.SupportIssueType
import com.thinking.orderapplication.domain.model.SupportIssueStatus
import java.math.BigDecimal

@Composable
fun OrderDetailsRoute(
    onBack: () -> Unit,
    showResumePayment: Boolean = false,
    onResumePayment: (Long) -> Unit = {},
    viewModel: OrderDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    OrderDetailsScreen(
        state, onBack, viewModel::loadOrder, showResumePayment, onResumePayment,
        onCancel = viewModel::cancelOrder,
        onRefreshTracking = viewModel::refreshTracking,
        onReportIssue = viewModel::reportIssue,
        onCancelIssue = viewModel::cancelIssue,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailsScreen(
    state: OrderDetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    showResumePayment: Boolean = false,
    onResumePayment: (Long) -> Unit = {},
    onCancel: () -> Unit = {},
    onRefreshTracking: () -> Unit = {},
    onReportIssue: (SupportIssueType, Long?, String, BigDecimal?) -> Unit = { _, _, _, _ -> },
    onCancelIssue: (Long) -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Order details") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back") }
                },
            )
        },
    ) { padding ->
        when {
            state.isLoading -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            state.order != null -> OrderContent(
                state = state,
                modifier = Modifier.padding(padding),
                showResumePayment = showResumePayment,
                onResumePayment = onResumePayment,
                onCancel = onCancel,
                onRefreshTracking = onRefreshTracking,
                onReportIssue = onReportIssue,
                onCancelIssue = onCancelIssue,
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ErrorContent(state.errorMessage ?: "The order could not be loaded.")
                Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) {
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
private fun OrderContent(
    state: OrderDetailsUiState,
    modifier: Modifier = Modifier,
    showResumePayment: Boolean = false,
    onResumePayment: (Long) -> Unit = {},
    onCancel: () -> Unit = {},
    onRefreshTracking: () -> Unit = {},
    onReportIssue: (SupportIssueType, Long?, String, BigDecimal?) -> Unit = { _, _, _, _ -> },
    onCancelIssue: (Long) -> Unit = {},
) {
    val order = checkNotNull(state.order)
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(order.orderNumber, style = MaterialTheme.typography.headlineSmall)
        Text("Order ID: ${order.id}", modifier = Modifier.padding(top = 8.dp))
        order.storeName?.let { Text("Store: $it", modifier = Modifier.padding(top = 6.dp)) }
        Text(
            "Status: ${formatOrderStatus(order.status)}",
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 6.dp),
        )
        customerFulfillmentLabel(order.storeFulfillmentStatus, order.mappedStatus)?.let {
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Store progress", style = MaterialTheme.typography.titleLarge)
            storeFulfillmentSteps(order.storeFulfillmentStatus).forEach { step ->
                Text(step, modifier = Modifier.padding(top = 8.dp))
            }
        }
        if (order.deliveryStatus.isCustomerVisible) {
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Delivery progress", style = MaterialTheme.typography.titleLarge)
            riderDeliverySteps(order.deliveryStatus).forEach { step ->
                Text(step, modifier = Modifier.padding(top = 8.dp))
            }
        }
        formatOrderDate(order.createdAt)?.let {
            Text("Created: $it", modifier = Modifier.padding(top = 6.dp))
        }
        HorizontalDivider(Modifier.padding(vertical = 20.dp))
        Text("Items", style = MaterialTheme.typography.titleLarge)
        order.items.forEach { item ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
            ) {
                Text(item.productName, style = MaterialTheme.typography.titleMedium)
                Text("Quantity: ${item.quantity}")
                Text("Unit price: ${item.price.toPlainString()}")
                item.variantName?.let { Text("Variant: $it") }
                Text("Line total: ${item.lineTotal.toPlainString()}")
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 20.dp))
        val price = order.priceBreakdown
        Text("Items subtotal: ${(order.originalSubtotal ?: price?.itemTotal ?: order.totalAmount).formatPrice(order.currency)}")
        order.appliedPromotion?.let { promotion ->
            Text("Promo ${promotion.code}: -${promotion.discountAmount.formatPrice(order.currency)}")
        }
        price?.let {
            Text("Discounted subtotal: ${it.discountedMerchandiseSubtotal.formatPrice(order.currency)}")
            Text("${order.taxName} (${order.taxRate.stripTrailingZeros().toPlainString()}%): ${it.tax.formatPrice(order.currency)}")
            Text("Delivery fee: ${it.deliveryFee.formatPrice(order.currency)}")
            Text("Platform fee: ${it.platformFee.formatPrice(order.currency)}")
            if (it.handlingFee.signum() > 0) {
                Text("Legacy handling fee: ${it.handlingFee.formatPrice(order.currency)}")
            }
        }
        Text("Total: ${(price?.payableAmount ?: order.totalAmount).formatPrice(order.currency)}",
            style = MaterialTheme.typography.headlineSmall)
        order.receiptNumber?.let { receiptNumber ->
            var showReceipt by remember(order.id) { mutableStateOf(false) }
            TextButton(onClick = { showReceipt = !showReceipt }) {
                Text(if (showReceipt) "Hide receipt" else "View receipt")
            }
            if (showReceipt) {
                Text("Order receipt", style = MaterialTheme.typography.titleLarge)
                Text("Receipt number: $receiptNumber")
                Text("Order: ${order.orderNumber}")
                Text("Store: ${order.storeName ?: "Unavailable"}")
                Text("Payment method: ${order.paymentMethod?.let(::paymentMethodLabel) ?: "Pending"}")
                Text("Final paid/due amount: ${(price?.payableAmount ?: order.totalAmount).formatPrice(order.currency)}")
            }
        }
        order.shippingAddress?.let { address ->
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Shipping address", style = MaterialTheme.typography.titleLarge)
            Text(listOfNotNull(address.fullName, address.addressLine1, address.addressLine2, address.city, address.state, address.postalCode, address.country).joinToString(", "))
            address.phone?.let { Text(it) }
        }
        if ((order.mappedStatus == com.thinking.orderapplication.domain.model.OrderStatus.CREATED ||
            order.mappedStatus == com.thinking.orderapplication.domain.model.OrderStatus.CONFIRMED) &&
            (order.storeFulfillmentStatus == StoreFulfillmentStatus.LEGACY_UNTRACKED ||
                order.storeFulfillmentStatus == StoreFulfillmentStatus.PENDING_ACCEPTANCE)) {
            Button(
                onClick = onCancel,
                enabled = !state.isCancelling,
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            ) {
                Text(if (state.isCancelling) "Cancelling…" else "Cancel order")
            }
        }
        TextButton(onClick = onRefreshTracking, modifier = Modifier.fillMaxWidth()) {
            Text("Refresh tracking")
        }
        state.tracking?.let { tracking ->
            Text("Carrier: ${tracking.carrier ?: "Not available"}")
            Text("Tracking number: ${tracking.trackingNumber ?: "Not available"}")
            tracking.shippedAt?.let { Text("Shipped: $it") }
            tracking.deliveredAt?.let { Text("Delivered: $it") }
        } ?: state.trackingMessage?.let { Text(it) }
        if (state.history.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Status history", style = MaterialTheme.typography.titleLarge)
            state.history.forEach { entry ->
                Text("${entry.status.name}: ${entry.createdAt ?: "Time unavailable"}")
            }
        }
        state.payment?.let { payment ->
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Payment", style = MaterialTheme.typography.titleLarge)
            Text("Method: ${paymentMethodLabel(payment.method)}")
            Text("Status: ${paymentStatusLabel(payment, order.mappedStatus)}")
            Text("Amount: ${payment.amount.formatPrice(payment.currency)}")
        }
        if (order.mappedStatus in setOf(
                com.thinking.orderapplication.domain.model.OrderStatus.CONFIRMED,
                com.thinking.orderapplication.domain.model.OrderStatus.SHIPPED,
                com.thinking.orderapplication.domain.model.OrderStatus.DELIVERED,
            )) {
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            SupportSection(state, order, onReportIssue, onCancelIssue)
        }
        state.operationMessage?.let { ErrorContent(it, Modifier.padding(top = 12.dp)) }
        if (showResumePayment && order.status == "CREATED" &&
            order.paymentMethod != com.thinking.orderapplication.domain.model.PaymentMethod.CASH_ON_DELIVERY) {
            Button(onClick = { onResumePayment(order.id) }, modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                Text("Resume payment")
            }
        }
    }
}

@Composable
private fun SupportSection(
    state: OrderDetailsUiState,
    order: Order,
    onReportIssue: (SupportIssueType, Long?, String, BigDecimal?) -> Unit,
    onCancelIssue: (Long) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var type by remember { mutableStateOf(SupportIssueType.MISSING_ITEM) }
    var itemId by remember { mutableStateOf<Long?>(null) }
    var description by remember { mutableStateOf("") }
    var requested by remember { mutableStateOf("") }
    val itemTypes = setOf(SupportIssueType.MISSING_ITEM, SupportIssueType.WRONG_ITEM, SupportIssueType.DAMAGED_ITEM, SupportIssueType.QUALITY_ISSUE, SupportIssueType.QUANTITY_ISSUE)
    Text("Support / Issues", style = MaterialTheme.typography.titleLarge)
    state.supportCases.forEach { issue ->
        Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text(issue.caseNumber, style = MaterialTheme.typography.titleMedium)
            Text("${issue.issueType.name.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase)} • ${issue.status.name.replace('_', ' ')}")
            Text(issue.description)
            issue.storeResponse?.let { Text("Store response: $it") }
            issue.resolutionNotes?.let { Text("Resolution: $it") }
            issue.refunds.forEach { refund -> Text("Refund ${refund.refundNumber}: ${refund.totalAmount.formatPrice(refund.currency)} • ${refund.status.name}") }
            issue.history.forEach { entry ->
                Text("${entry.status.name.replace('_', ' ')}: ${entry.note ?: "Status updated"}")
            }
            if (issue.status == SupportIssueStatus.OPEN) TextButton(enabled = !state.supportSubmitting, onClick = { onCancelIssue(issue.id) }) { Text("Cancel issue") }
        }
    }
    if (state.supportLoading) Text("Loading support cases…")
    state.supportMessage?.let { ErrorContent(it, Modifier.padding(top = 8.dp)) }
    TextButton(onClick = { open = !open }) { Text(if (open) "Close issue form" else "Report an issue") }
    if (open) {
        Text("Issue type", style = MaterialTheme.typography.titleMedium)
        SupportIssueType.entries.forEach { candidate ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = type == candidate, onClick = { type = candidate; if (candidate !in itemTypes) itemId = null })
                Text(candidate.name.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase))
            }
        }
        if (type in itemTypes) {
            Text("Affected item", style = MaterialTheme.typography.titleMedium)
            order.items.forEach { item -> Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = itemId == item.id, onClick = { itemId = item.id })
                Text("${item.productName} × ${item.quantity}")
            } }
        }
        OutlinedTextField(value = description, onValueChange = { if (it.length <= 2000) description = it }, label = { Text("Describe the issue") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = requested, onValueChange = { requested = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Requested refund amount (optional)") }, modifier = Modifier.fillMaxWidth())
        val amount = requested.toBigDecimalOrNull()
        Button(
            enabled = !state.supportSubmitting && description.isNotBlank() && (type !in itemTypes || itemId != null) && (requested.isBlank() || amount?.signum() == 1),
            onClick = { onReportIssue(type, itemId, description, amount) },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        ) { Text(if (state.supportSubmitting) "Submitting…" else "Submit issue") }
    }
}
