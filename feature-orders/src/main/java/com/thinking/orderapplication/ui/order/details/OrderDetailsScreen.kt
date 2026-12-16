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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.thinking.orderapplication.domain.model.SupportIssueStatus

@Composable
fun OrderDetailsRoute(
    onBack: () -> Unit,
    showResumePayment: Boolean = false,
    onResumePayment: (Long) -> Unit = {},
    onTracking: (Long) -> Unit = {},
    onReceipt: (Long) -> Unit = {},
    onReportIssue: (Long) -> Unit = {},
    onIssueDetails: (Long) -> Unit = {},
    onRefundDetails: (Long) -> Unit = {},
    viewModel: OrderDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    OrderDetailsScreen(
        state, onBack, viewModel::loadOrder, showResumePayment, { id -> viewModel.navigate { onResumePayment(id) } },
        onCancel = viewModel::cancelOrder,
        onTracking = { id -> viewModel.navigate { onTracking(id) } },
        onReceipt = { id -> viewModel.navigate { onReceipt(id) } },
        onReportIssue = { id -> viewModel.navigate { onReportIssue(id) } },
        onIssueDetails = { id -> viewModel.navigate { onIssueDetails(id) } },
        onRefundDetails = { id -> viewModel.navigate { onRefundDetails(id) } },
        onCancelIssue = viewModel::cancelIssue,
        billing = { OrderBillingSection(it) },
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
    onTracking: (Long) -> Unit = {},
    onReceipt: (Long) -> Unit = {},
    onReportIssue: (Long) -> Unit = {},
    onIssueDetails: (Long) -> Unit = {},
    onRefundDetails: (Long) -> Unit = {},
    onCancelIssue: (Long) -> Unit = {},
    billing: @Composable (Long) -> Unit = {},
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
                onTracking = onTracking,
                onReceipt = onReceipt,
                onReportIssue = onReportIssue,
                onIssueDetails = onIssueDetails,
                onRefundDetails = onRefundDetails,
                onCancelIssue = onCancelIssue,
                billing = billing,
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
    onTracking: (Long) -> Unit = {},
    onReceipt: (Long) -> Unit = {},
    onReportIssue: (Long) -> Unit = {},
    onIssueDetails: (Long) -> Unit = {},
    onRefundDetails: (Long) -> Unit = {},
    onCancelIssue: (Long) -> Unit = {},
    billing: @Composable (Long) -> Unit = {},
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
        order.deliveryMethod?.let {
            val label = when (it) { "SELLER" -> "Delivered by the Store"; "THIRD_PARTY" -> "Delivered by a delivery partner"; else -> "Delivered by Bazaarilla" }
            Text(label, modifier = Modifier.padding(top = 6.dp))
        }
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
        deliveryPinForDisplay(order)?.let { pin ->
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Delivery PIN", style = MaterialTheme.typography.titleLarge)
            Text(pin, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 8.dp))
            Text(
                "Share this PIN only with your Rider when the order reaches you.",
                modifier = Modifier.padding(top = 8.dp),
            )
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
            val taxLabel = if (order.taxName == "Supply tax") "Recorded supply tax" else order.taxName
            Text("$taxLabel: ${it.tax.formatPrice(order.currency)}")
            Text("Delivery fee: ${it.deliveryFee.formatPrice(order.currency)}")
            Text("Platform fee: ${it.platformFee.formatPrice(order.currency)}")
            if (it.handlingFee.signum() > 0) {
                Text("Legacy handling fee: ${it.handlingFee.formatPrice(order.currency)}")
            }
        }
        Text("Total: ${(price?.payableAmount ?: order.totalAmount).formatPrice(order.currency)}",
            style = MaterialTheme.typography.headlineSmall)
        order.receiptNumber?.let { receiptNumber ->
            TextButton(onClick = { onReceipt(order.id) }) { Text("View operational receipt $receiptNumber") }
        }
        billing(order.id)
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
        TextButton(onClick = { onTracking(order.id) }, modifier = Modifier.fillMaxWidth()) {
            Text("View tracking and timeline")
        }
        state.payment?.let { payment ->
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Payment", style = MaterialTheme.typography.titleLarge)
            Text("Method: ${paymentMethodLabel(payment.method)}")
            Text("Status: ${paymentStatusLabel(payment, order.mappedStatus)}")
            Text("Amount: ${payment.amount.formatPrice(payment.currency)}")
            if (state.supplyRefunds?.refunds.isNullOrEmpty() && payment.status == com.thinking.orderapplication.domain.model.PaymentStatus.REFUNDED) {
                payment.refundAmount?.takeIf { it.signum() > 0 }?.let {
                    Text("Refunded amount: ${it.formatPrice(payment.currency)}")
                }
            }
        }
        state.supplyRefundMessage?.let { Text(it) }
        if (state.supplyRefunds?.historicalRefundUnderReview == true) Text("Refund under review")
        state.supplyRefunds?.takeIf { it.refunds.isNotEmpty() }?.let { refunds ->
            Text("Refund activity", style = MaterialTheme.typography.titleLarge)
            Text("Confirmed refunds: ${refunds.confirmedAmount.formatPrice(order.currency)}")
            refunds.refunds.forEach { refund ->
                val label = when (refund.status) {
                    "FUNDING_REVIEW" -> "Refund under review"
                    "APPROVED", "SUBMITTING", "PROVIDER_PENDING" -> "Refund pending"
                    "UNKNOWN" -> "Refund outcome not yet confirmed"
                    "CONFIRMED" -> "Refund confirmed"
                    "NO_FUNDS_MOVED" -> "Refund not completed"
                    else -> "Refund status unavailable"
                }
                Text("$label · ${refund.gross.formatPrice(refund.currency)}")
            }
        }
        if (order.mappedStatus in setOf(
                com.thinking.orderapplication.domain.model.OrderStatus.CONFIRMED,
                com.thinking.orderapplication.domain.model.OrderStatus.SHIPPED,
                com.thinking.orderapplication.domain.model.OrderStatus.DELIVERED,
            )) {
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            SupportSection(state, order, onReportIssue, onIssueDetails, onRefundDetails, onCancelIssue)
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

internal fun deliveryPinForDisplay(order: Order): String? = order.deliveryPin?.takeIf {
    it.matches(Regex("\\d{6}")) && order.deliveryStatus.isPinHandoffActive
}

@Composable
private fun SupportSection(
    state: OrderDetailsUiState,
    order: Order,
    onReportIssue: (Long) -> Unit,
    onIssueDetails: (Long) -> Unit,
    onRefundDetails: (Long) -> Unit,
    onCancelIssue: (Long) -> Unit,
) {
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
            TextButton(onClick = { onIssueDetails(issue.id) }) { Text("View issue details") }
            issue.refunds.forEach { refund ->
                TextButton(onClick = { onRefundDetails(refund.id) }) { Text("View refund ${refund.refundNumber}") }
            }
            if (issue.status == SupportIssueStatus.OPEN) TextButton(enabled = !state.supportSubmitting, onClick = { onCancelIssue(issue.id) }) { Text("Cancel issue") }
        }
    }
    if (state.supportLoading) Text("Loading support cases…")
    state.supportMessage?.let { ErrorContent(it, Modifier.padding(top = 8.dp)) }
    TextButton(onClick = { onReportIssue(order.id) }) { Text("Report an issue") }
}
