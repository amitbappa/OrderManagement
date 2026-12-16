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
import com.thinking.orderapplication.domain.model.*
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
    sandboxPaymentAllowed: Boolean = false,
    viewModel: PaymentViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.orderConfirmed) {
        if (state.orderConfirmed) viewModel.withCurrentRoute { state.payment?.orderId?.let(onSuccess) }
    }
    LaunchedEffect(state.checkoutExitMessage) {
        state.checkoutExitMessage?.let { message ->
            viewModel.withCurrentRoute {
                viewModel.consumeCheckoutExit()
                onCheckoutInterrupted(message)
            }
        }
    }
    val routeScope = rememberCoroutineScope()
    val effectiveBack = if (state.payment?.status == PaymentStatus.SUCCESS) onBackAfterSuccess else onBack
    val effectiveOrderDetails: (Long) -> Unit = { orderId ->
        routeScope.launch {
            viewModel.withCurrentRoute {
                if (state.payment?.status == PaymentStatus.SUCCESS) onOrderDetailsAfterSuccess(orderId)
                else onOrderDetails(orderId)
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
        host != null, sandboxPaymentAllowed,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(state: PaymentUiState, onBack: () -> Unit, onOrderDetails: (Long) -> Unit,
    onSelect: (SandboxPaymentScenario) -> Unit, onProcess: () -> Unit, onRefresh: () -> Unit, onRetry: () -> Unit,
    onRazorpay: () -> Unit, razorpayAvailable: Boolean, sandboxPaymentAllowed: Boolean) {
    BackHandler(enabled = state.payment?.status == PaymentStatus.SUCCESS, onBack = onBack)
    Scaffold(topBar = { TopAppBar(title = { Text("Payment") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (sandboxPaymentAllowed) {
                Text("Development sandbox controls", color = MaterialTheme.colorScheme.error)
            }
            if (state.isLoading && state.payment == null) { CircularProgressIndicator(); return@Column }
            if (razorpayAvailable && shouldOfferRazorpay(state.payment)) {
                Button(
                    onClick = onRazorpay,
                    enabled = !state.isProcessing && !state.isVerifying && state.razorpayCheckout == null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (state.isVerifying) "Verifying payment…" else "Pay securely with Razorpay")
                }
            }
            state.payment?.let { p ->
                Text("Order: ${p.orderNumber} (#${p.orderId})", style = MaterialTheme.typography.titleLarge)
                Text("Reference: ${p.paymentReference}")
                Text("Amount: ${p.amount.toPlainString()} ${p.currency}", style = MaterialTheme.typography.headlineSmall)
                Text("Method: ${p.method.name}")
                Text(paymentStatusLabel(p.status), color = MaterialTheme.colorScheme.primary)
                if (p.status == PaymentStatus.PENDING && sandboxPaymentAllowed) {
                    ScenarioRow("Successful test payment", SandboxPaymentScenario.SANDBOX_SUCCESS, state, onSelect)
                    ScenarioRow("Failed test payment", SandboxPaymentScenario.SANDBOX_FAILURE, state, onSelect)
                    Button(
                        onClick = onProcess,
                        enabled = isRunTestPaymentEnabled(state),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.isProcessing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (state.isProcessing) "Running Test Payment…" else "Run Test Payment")
                    }
                }
                if (p.status == PaymentStatus.FAILED) Button(onClick = onRetry, enabled = !state.isProcessing) { Text("Retry this payment") }
                if (!shouldShowPaymentRefresh(p.status)) {
                    Button(onClick = { onOrderDetails(p.orderId) }, modifier = Modifier.fillMaxWidth()) { Text("Track order") }
                    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to orders") }
                } else {
                    OutlinedButton(onClick = onRefresh, enabled = !state.isProcessing && !state.isRefreshing) { Text("Refresh status") }
                    TextButton(onClick = { onOrderDetails(p.orderId) }) { Text("View order details") }
                }
            }
            state.errorMessage?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error)
                OutlinedButton(
                    onClick = {
                        if (state.payment?.status == PaymentStatus.PENDING && state.selectedScenario != null) onProcess()
                        else onRefresh()
                    },
                    enabled = !state.isProcessing && !state.isRefreshing,
                ) { Text("Retry") }
            }
        }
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
