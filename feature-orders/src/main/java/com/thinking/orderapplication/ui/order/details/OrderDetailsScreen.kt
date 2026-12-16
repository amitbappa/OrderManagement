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
import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.PaymentStatus
import com.thinking.orderapplication.ui.common.BazaarillaBackAction
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.common.BazaarillaSecondaryButton
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
    bazaarilla: Boolean = false,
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
        billing = { OrderBillingSection(it, styled = bazaarilla) },
        bazaarilla = bazaarilla,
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
    bazaarilla: Boolean = false,
) = BazaarillaTheme(enabled = bazaarilla) {
    Scaffold(
        topBar = {
            if (bazaarilla) BazaarillaScreenHeader(
                title = "Order details", reflowTitle = true, titleReflowWidth = 216.dp, navigation = { BazaarillaBackAction("Back", onBack) },
            ) else TopAppBar(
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
                styled = bazaarilla,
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
                if (bazaarilla) BazaarillaPrimaryButton(onRetry, Modifier.padding(top = 16.dp)) { Text("Retry") }
                else Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) { Text("Retry") }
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
    styled: Boolean = false,
) {
    val order = checkNotNull(state.order)
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(if (styled) BazaarillaDesign.screenInset else 20.dp),
        verticalArrangement = Arrangement.spacedBy(if (styled) BazaarillaDesign.spacingMedium else 0.dp),
    ) {
        OrderJourneyGroup(styled, container = orderIdentitySurface(order.orderChannel)) {
            Text(order.orderNumber, style = MaterialTheme.typography.headlineSmall)
            Text("Order ID: ${order.id}", modifier = Modifier.padding(top = if (styled) 0.dp else 8.dp))
            order.storeName?.let { Text("Store: $it") }
            order.deliveryMethod?.let {
                val label = when (it) {
                    "SELLER" -> "Delivered by the Store"
                    "THIRD_PARTY" -> "Delivered by a delivery partner"
                    else -> "Delivered by Bazaarilla"
                }
                Text(label)
            }
            Text(
                "Status: ${formatOrderStatus(order.status)}",
                color = when {
                    !styled -> MaterialTheme.colorScheme.primary
                    order.mappedStatus == OrderStatus.CANCELLED -> MaterialTheme.colorScheme.error
                    order.mappedStatus == OrderStatus.DELIVERED -> BazaarillaDesign.statusSuccess
                    else -> MaterialTheme.colorScheme.onSurface
                },
                style = if (styled) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        customerFulfillmentLabel(order.storeFulfillmentStatus, order.mappedStatus)?.let {
            OrderProgress("Store progress", storeFulfillmentSteps(order.storeFulfillmentStatus), styled)
        }
        if (order.deliveryStatus.isCustomerVisible) {
            OrderProgress("Delivery progress", riderDeliverySteps(order.deliveryStatus), styled)
        }
        deliveryPinForDisplay(order)?.let { pin ->
            OrderJourneyGroup(styled, divider = true) {
                OrderJourneyHeading("Delivery PIN")
                Text(pin, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = if (styled) 0.dp else 8.dp))
                Text("Share this PIN only with your Rider when the order reaches you.")
            }
        }
        formatOrderDate(order.createdAt)?.let {
            Text("Created: $it", modifier = Modifier.padding(top = if (styled) 0.dp else 6.dp),
                style = if (styled) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyLarge)
        }
        OrderJourneyGroup(styled, divider = true) {
            OrderJourneyHeading("Items")
            order.items.forEach { item ->
                Column(Modifier.fillMaxWidth().padding(top = if (styled) BazaarillaDesign.spacingExtraSmall else 14.dp)) {
                    Text(item.productName, style = MaterialTheme.typography.titleMedium)
                    Text("Quantity: ${item.quantity}")
                    Text("Unit price: ${item.price.toPlainString()}")
                    item.variantName?.let { Text("Variant: $it") }
                    Text("Line total: ${item.lineTotal.toPlainString()}")
                }
            }
        }
        OrderJourneyGroup(styled, divider = true) {
            val price = order.priceBreakdown
            OrderAmountRow("Items subtotal", (order.originalSubtotal ?: price?.itemTotal ?: order.totalAmount).formatPrice(order.currency), styled)
            order.appliedPromotion?.let { promotion ->
                OrderAmountRow("Promo ${promotion.code}", "-${promotion.discountAmount.formatPrice(order.currency)}", styled)
            }
            price?.let {
                OrderAmountRow("Discounted subtotal", it.discountedMerchandiseSubtotal.formatPrice(order.currency), styled)
                val taxLabel = if (order.taxName == "Supply tax") "Recorded supply tax" else order.taxName
                OrderAmountRow(taxLabel, it.tax.formatPrice(order.currency), styled)
                OrderAmountRow("Delivery fee", it.deliveryFee.formatPrice(order.currency), styled)
                OrderAmountRow("Platform fee", it.platformFee.formatPrice(order.currency), styled)
                if (it.handlingFee.signum() > 0) OrderAmountRow("Legacy handling fee", it.handlingFee.formatPrice(order.currency), styled)
            }
            OrderAmountRow("Total", (price?.payableAmount ?: order.totalAmount).formatPrice(order.currency), styled, total = true)
            order.receiptNumber?.let { number ->
                OrderJourneyTextAction("View operational receipt $number", styled, onClick = { onReceipt(order.id) })
            }
        }
        billing(order.id)
        order.shippingAddress?.let { address ->
            OrderJourneyGroup(styled, divider = true) {
                OrderJourneyHeading("Shipping address")
                Text(listOfNotNull(address.fullName, address.addressLine1, address.addressLine2, address.city, address.state, address.postalCode, address.country).joinToString(", "))
                address.phone?.let { Text(it) }
            }
        }
        if (order.mappedStatus in setOf(OrderStatus.CREATED, OrderStatus.CONFIRMED) &&
            order.storeFulfillmentStatus in setOf(StoreFulfillmentStatus.LEGACY_UNTRACKED, StoreFulfillmentStatus.PENDING_ACCEPTANCE)) {
            val label = if (state.isCancelling) "Cancelling…" else "Cancel order"
            if (styled) BazaarillaSecondaryButton(onCancel, Modifier.fillMaxWidth(), enabled = !state.isCancelling) {
                Text(label, color = if (state.isCancelling) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
            } else Button(onCancel, Modifier.fillMaxWidth().padding(top = 20.dp), enabled = !state.isCancelling) { Text(label) }
        }
        if (styled) BazaarillaSecondaryButton({ onTracking(order.id) }, Modifier.fillMaxWidth()) { Text("View tracking and timeline") }
        else TextButton(onClick = { onTracking(order.id) }, modifier = Modifier.fillMaxWidth()) { Text("View tracking and timeline") }
        OrderPaymentSummary(state, order, styled)
        if (order.mappedStatus in setOf(OrderStatus.CONFIRMED, OrderStatus.SHIPPED, OrderStatus.DELIVERED)) {
            OrderJourneyGroup(styled, divider = true) {
                SupportSection(state, order, onReportIssue, onIssueDetails, onRefundDetails, onCancelIssue, styled)
            }
        }
        state.operationMessage?.let { ErrorContent(it, Modifier.padding(top = if (styled) 0.dp else 12.dp)) }
        if (showResumePayment && order.status == "CREATED" && order.paymentMethod != PaymentMethod.CASH_ON_DELIVERY) {
            if (styled) BazaarillaPrimaryButton({ onResumePayment(order.id) }, Modifier.fillMaxWidth()) { Text("Resume payment") }
            else Button(onClick = { onResumePayment(order.id) }, modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) { Text("Resume payment") }
        }
    }
}

@Composable
private fun OrderProgress(title: String, steps: List<String>, styled: Boolean) {
    OrderJourneyGroup(styled, divider = true) {
        OrderJourneyHeading(title)
        steps.forEach { step ->
            Text(step, modifier = Modifier.padding(top = if (styled) 0.dp else 8.dp),
                color = if (styled && step.startsWith("✓")) BazaarillaDesign.statusSuccess else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun OrderPaymentSummary(state: OrderDetailsUiState, order: Order, styled: Boolean) {
    val payment = state.payment
    val supply = state.supplyRefunds
    if (payment == null && supply == null && state.supplyRefundMessage == null) return
    OrderJourneyGroup(styled, divider = payment != null) {
        payment?.let {
            OrderJourneyHeading("Payment")
            Text("Method: ${paymentMethodLabel(it.method)}")
            Text("Status: ${paymentStatusLabel(it, order.mappedStatus)}")
            Text("Amount: ${it.amount.formatPrice(it.currency)}")
            if (supply?.refunds.isNullOrEmpty() && it.status == PaymentStatus.REFUNDED) {
                it.refundAmount?.takeIf { amount -> amount.signum() > 0 }?.let { amount ->
                    Text("Refunded amount: ${amount.formatPrice(it.currency)}")
                }
            }
        }
        state.supplyRefundMessage?.let { Text(it) }
        if (supply?.historicalRefundUnderReview == true) Text("Refund under review")
        if (supply != null && supply.refunds.isNotEmpty()) {
            OrderJourneyHeading("Refund activity")
            Text("Confirmed refunds: ${supply.confirmedAmount.formatPrice(order.currency)}")
            supply.refunds.forEach { refund ->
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
    styled: Boolean,
) {
    OrderJourneyHeading("Support / Issues")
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
            OrderJourneyTextAction("View issue details", styled, onClick = { onIssueDetails(issue.id) })
            issue.refunds.forEach { refund ->
                OrderJourneyTextAction("View refund ${refund.refundNumber}", styled, onClick = { onRefundDetails(refund.id) })
            }
            if (issue.status == SupportIssueStatus.OPEN) OrderJourneyTextAction("Cancel issue", styled, onClick = { onCancelIssue(issue.id) }, enabled = !state.supportSubmitting)
        }
    }
    if (state.supportLoading) Text("Loading support cases…")
    state.supportMessage?.let { ErrorContent(it, Modifier.padding(top = 8.dp)) }
    OrderJourneyTextAction("Report an issue", styled, onClick = { onReportIssue(order.id) })
}
