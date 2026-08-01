package com.thinking.orderapplication.ui.payment

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.model.*

@Composable
fun PaymentRoute(onBack: () -> Unit, onSuccess: (Long) -> Unit, onOrderDetails: (Long) -> Unit, viewModel: PaymentViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.orderConfirmed) { if (state.orderConfirmed) state.payment?.orderId?.let(onSuccess) }
    PaymentScreen(state, onBack, onOrderDetails, viewModel::select, viewModel::process, viewModel::refresh, viewModel::retry)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(state: PaymentUiState, onBack: () -> Unit, onOrderDetails: (Long) -> Unit,
    onSelect: (SandboxPaymentScenario) -> Unit, onProcess: () -> Unit, onRefresh: () -> Unit, onRetry: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Test Payment") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Development sandbox only — this is not a real financial transaction.", color = MaterialTheme.colorScheme.error)
            if (state.isLoading && state.payment == null) { CircularProgressIndicator(); return@Column }
            state.payment?.let { p ->
                Text("Order: ${p.orderNumber} (#${p.orderId})", style = MaterialTheme.typography.titleLarge)
                Text("Reference: ${p.paymentReference}")
                Text("Amount: ${p.amount.toPlainString()} ${p.currency}", style = MaterialTheme.typography.headlineSmall)
                Text("Method: ${p.method.name}")
                Text("Status: ${p.status.name}", color = MaterialTheme.colorScheme.primary)
                if (p.status == PaymentStatus.PENDING) {
                    ScenarioRow("Successful test payment", SandboxPaymentScenario.SANDBOX_SUCCESS, state, onSelect)
                    ScenarioRow("Failed test payment", SandboxPaymentScenario.SANDBOX_FAILURE, state, onSelect)
                    ScenarioRow("Pending test payment", SandboxPaymentScenario.SANDBOX_PENDING, state, onSelect)
                    Button(onClick = onProcess, enabled = !state.isProcessing) { Text(if (state.isProcessing) "Processing…" else "Run test payment") }
                }
                if (p.status == PaymentStatus.FAILED) Button(onClick = onRetry, enabled = !state.isProcessing) { Text("Retry this payment") }
                OutlinedButton(onClick = onRefresh, enabled = !state.isProcessing && !state.isRefreshing) { Text("Refresh status") }
                TextButton(onClick = { onOrderDetails(p.orderId) }) { Text("View order details") }
            }
            state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable private fun ScenarioRow(label: String, scenario: SandboxPaymentScenario, state: PaymentUiState, select: (SandboxPaymentScenario) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(state.selectedScenario == scenario, { select(scenario) }, enabled = !state.isProcessing); Text(label) }
}
