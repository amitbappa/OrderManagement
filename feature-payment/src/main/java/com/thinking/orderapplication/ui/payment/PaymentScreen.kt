package com.thinking.orderapplication.ui.payment

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.ui.common.BazaarillaBackAction
import com.thinking.orderapplication.ui.common.BazaarillaPanel
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.common.BazaarillaSecondaryButton
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import org.json.JSONObject
import kotlinx.coroutines.launch

@Composable
fun PaymentRoute(
    onBack: () -> Unit,
    onBackAfterSuccess: () -> Unit,
    onSuccess: (Long) -> Unit,
    onOrderDetails: (Long) -> Unit,
    onOrderDetailsAfterSuccess: (Long) -> Unit,
    onCheckoutInterrupted: (String) -> Unit = {},
    onLeavingPayment: (SessionGeneration) -> Boolean = { true },
    isCurrentPayment: () -> Boolean = { true },
    consumeNewPaymentAuthorization: () -> Boolean = { false },
    sandboxPaymentAllowed: Boolean = false,
    bazaarillaChannel: OrderChannel? = null,
    viewModel: PaymentViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.start(isCurrentPayment() && consumeNewPaymentAuthorization())
    }
    LaunchedEffect(state.orderConfirmed) {
        if (state.orderConfirmed) viewModel.withCurrentRoute { generation ->
            if (onLeavingPayment(generation)) state.payment?.orderId?.let(onSuccess)
        }
    }
    LaunchedEffect(state.checkoutExitMessage) {
        state.checkoutExitMessage?.let { message ->
            viewModel.withCurrentRoute { generation ->
                if (onLeavingPayment(generation)) {
                    viewModel.consumeCheckoutExit()
                    onCheckoutInterrupted(message)
                }
            }
        }
    }
    val routeScope = rememberCoroutineScope()
    val effectiveBack: () -> Unit = {
        routeScope.launch {
            if (!isCurrentPayment()) return@launch
            viewModel.acknowledgeVisibleFailure(state.payment)
            viewModel.withCurrentRoute { generation ->
                if (onLeavingPayment(generation)) {
                    if (viewModel.state.value.payment?.status == PaymentStatus.SUCCESS) onBackAfterSuccess()
                    else onBack()
                }
            }
        }
    }
    val effectiveOrderDetails: (Long) -> Unit = { orderId ->
        routeScope.launch {
            if (!isCurrentPayment()) return@launch
            viewModel.acknowledgeVisibleFailure(state.payment)
            viewModel.withCurrentRoute { generation ->
                if (onLeavingPayment(generation)) {
                    if (viewModel.state.value.payment?.status == PaymentStatus.SUCCESS) onOrderDetailsAfterSuccess(orderId)
                    else onOrderDetails(orderId)
                }
            }
        }
    }
    val checkout = state.razorpayCheckout
    val host = LocalContext.current as? RazorpayCheckoutHost
    LaunchedEffect(checkout) {
        if (checkout != null && host != null) {
            viewModel.withCurrentRoute { generation ->
                val options = JSONObject().apply {
                    put("key", checkout.keyId)
                    put("order_id", checkout.providerOrderId)
                    put("amount", checkout.amountMinor)
                    put("currency", checkout.currency)
                    put("name", "FoodNest")
                    put("description", "Order ${checkout.paymentReference}")
                    put("retry", JSONObject().put("enabled", false))
                }
                host.launchRazorpay(options, generation, viewModel::razorpaySuccess) { _, message ->
                    viewModel.razorpayFailure(message)
                }
            }
        }
    }
    PaymentScreen(
        state, effectiveBack, effectiveOrderDetails, viewModel::select, viewModel::process,
        viewModel::refresh, viewModel::retry, viewModel::beginRazorpay,
        host != null, sandboxPaymentAllowed, bazaarillaChannel,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(state: PaymentUiState, onBack: () -> Unit, onOrderDetails: (Long) -> Unit,
    onSelect: (SandboxPaymentScenario) -> Unit, onProcess: () -> Unit, onRefresh: () -> Unit, onRetry: () -> Unit,
    onRazorpay: () -> Unit, razorpayAvailable: Boolean, sandboxPaymentAllowed: Boolean,
    bazaarillaChannel: OrderChannel? = null,
) {
    BackHandler(onBack = onBack)
    val styled = bazaarillaChannel != null &&
        (state.payment == null || state.payment.status in setOf(PaymentStatus.PENDING, PaymentStatus.FAILED))
    BazaarillaTheme(enabled = styled) {
        Scaffold(topBar = {
            if (styled) BazaarillaScreenHeader("Payment", { BazaarillaBackAction("Back", onBack) }, reflowTitle = true, titleReflowWidth = 216.dp)
            else TopAppBar(title = { Text("Payment") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } })
        }) { pad ->
            Column(
                Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())
                    .navigationBarsPadding().padding(if (styled) BazaarillaDesign.screenInset else 20.dp),
                verticalArrangement = Arrangement.spacedBy(if (styled) BazaarillaDesign.spacingMedium else 12.dp),
            ) {
                if (sandboxPaymentAllowed) Text("Development sandbox controls", color = MaterialTheme.colorScheme.error)
                if (state.isLoading && state.payment == null) {
                    CircularProgressIndicator()
                    return@Column
                }
                if (razorpayAvailable && (state.payment != null || !state.existingPaymentRequired) &&
                    shouldOfferRazorpay(state.payment)
                ) {
                    PaymentAction(
                        if (state.isVerifying) "Verifying payment…" else "Pay securely with Razorpay",
                        onRazorpay, styled, enabled = !state.isProcessing && !state.isVerifying && state.razorpayCheckout == null,
                        modifier = Modifier.fillMaxWidth(), primary = true,
                    )
                }
                state.payment?.let { payment ->
                    if (styled) {
                        val container = if (bazaarillaChannel == OrderChannel.MARKET) BazaarillaDesign.marketSupportingSurface
                            else MaterialTheme.colorScheme.primaryContainer
                        BazaarillaPanel(Modifier.fillMaxWidth(), containerColor = container) {
                            Column(Modifier.padding(BazaarillaDesign.screenInset), verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall)) {
                                ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                                    PaymentSummary(payment, styled = true)
                                }
                            }
                        }
                    } else PaymentSummary(payment, styled = false)
                    if (payment.status == PaymentStatus.PENDING && sandboxPaymentAllowed) {
                        ScenarioRow("Successful test payment", SandboxPaymentScenario.SANDBOX_SUCCESS, state, onSelect)
                        ScenarioRow("Failed test payment", SandboxPaymentScenario.SANDBOX_FAILURE, state, onSelect)
                        Button(onClick = onProcess, enabled = isRunTestPaymentEnabled(state), modifier = Modifier.fillMaxWidth()) {
                            if (state.isProcessing) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (state.isProcessing) "Running Test Payment…" else "Run Test Payment")
                        }
                    }
                    if (payment.status == PaymentStatus.FAILED) {
                        PaymentAction("Retry this payment", onRetry, styled, enabled = !state.isProcessing, primary = true)
                    }
                    if (!shouldShowPaymentRefresh(payment.status)) {
                        Button(onClick = { onOrderDetails(payment.orderId) }, modifier = Modifier.fillMaxWidth()) { Text("Track order") }
                        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to orders") }
                    } else {
                        PaymentAction("Refresh status", onRefresh, styled, enabled = !state.isProcessing && !state.isRefreshing)
                        TextButton(
                            onClick = { onOrderDetails(payment.orderId) },
                            modifier = if (styled) Modifier.heightIn(min = BazaarillaDesign.touchTarget) else Modifier,
                        ) { Text("View order details") }
                    }
                }
                state.errorMessage?.let { message ->
                    Text(message, color = MaterialTheme.colorScheme.error)
                    PaymentAction("Retry", {
                        if (state.payment?.status == PaymentStatus.PENDING && state.selectedScenario != null) onProcess()
                        else onRefresh()
                    }, styled, enabled = !state.isProcessing && !state.isRefreshing)
                }
            }
        }
    }
}

@Composable
private fun PaymentSummary(payment: Payment, styled: Boolean) {
    Text("Order: ${payment.orderNumber} (#${payment.orderId})", style = MaterialTheme.typography.titleLarge)
    Text("Reference: ${payment.paymentReference}")
    Text("Amount: ${payment.amount.toPlainString()} ${payment.currency}", style = MaterialTheme.typography.headlineSmall)
    Text("Method: ${payment.method.name}")
    Text(
        paymentStatusLabel(payment.status),
        color = when {
            !styled -> MaterialTheme.colorScheme.primary
            payment.status == PaymentStatus.FAILED -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurface
        },
        style = if (styled) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyLarge,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun PaymentAction(
    label: String,
    onClick: () -> Unit,
    styled: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
) {
    when {
        styled && primary -> BazaarillaPrimaryButton(onClick, modifier, enabled) { Text(label) }
        styled -> BazaarillaSecondaryButton(onClick, modifier, enabled) { Text(label) }
        primary -> Button(onClick, modifier, enabled) { Text(label) }
        else -> OutlinedButton(onClick, modifier, enabled) { Text(label) }
    }
}

@Composable
private fun ScenarioRow(label: String, scenario: SandboxPaymentScenario, state: PaymentUiState, select: (SandboxPaymentScenario) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RadioButton(state.selectedScenario == scenario, { select(scenario) }, enabled = !state.isProcessing)
        Text(label)
    }
}

internal fun isRunTestPaymentEnabled(state: PaymentUiState): Boolean =
    state.payment?.status == PaymentStatus.PENDING &&
        state.selectedScenario in setOf(SandboxPaymentScenario.SANDBOX_SUCCESS, SandboxPaymentScenario.SANDBOX_FAILURE) &&
        !state.isProcessing && !state.isRefreshing

internal fun shouldShowPaymentRefresh(status: PaymentStatus): Boolean = status != PaymentStatus.SUCCESS

internal fun paymentStatusLabel(status: PaymentStatus): String = when (status) {
    PaymentStatus.PENDING -> "Awaiting payment"
    PaymentStatus.SUCCESS -> "Payment successful"
    PaymentStatus.FAILED -> "Payment failed"
    PaymentStatus.REFUND_PENDING -> "Refund pending"
    PaymentStatus.REFUNDED -> "Refunded"
    PaymentStatus.REFUND_FAILED -> "Refund failed"
}

fun isSandboxPaymentFlowAvailable(isDebugBuild: Boolean): Boolean = isDebugBuild

/** Mirrors existing checkout-initiation guards; advanced orders use status refresh, never a new checkout. */
internal fun shouldOfferRazorpay(payment: Payment?): Boolean = payment == null ||
    (payment.method == PaymentMethod.RAZORPAY && payment.orderStatus == "CREATED" &&
        payment.status in setOf(PaymentStatus.PENDING, PaymentStatus.FAILED))
