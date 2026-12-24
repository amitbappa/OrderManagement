package com.thinking.orderapplication.ui.checkout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.ui.cart.EmptyCartContent
import com.thinking.orderapplication.ui.common.BazaarillaPanel
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.common.BazaarillaSecondaryButton
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme

@Composable
fun CheckoutRoute(
    onBack: () -> Unit,
    onOrderCreated: (CheckoutNavigationEvent) -> Unit,
    onManageAddresses: () -> Unit,
    onResumePayment: (Long) -> Unit = {},
    paymentReturnMessage: String? = null,
    onPaymentReturnConsumed: () -> Unit = {},
    returnedAddressId: Long? = null,
    onReturnedAddressConsumed: () -> Unit = {},
    viewModel: CheckoutViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navigationEvent by viewModel.navigationEvent.collectAsStateWithLifecycle()
    LaunchedEffect(navigationEvent) {
        navigationEvent?.let { event ->
            viewModel.navigateToCreatedOrder(event, onOrderCreated)
        }
    }
    LaunchedEffect(paymentReturnMessage) {
        paymentReturnMessage?.let {
            viewModel.paymentReturned(it)
            onPaymentReturnConsumed()
        }
    }
    LaunchedEffect(returnedAddressId) {
        returnedAddressId?.let {
            viewModel.selectAddress(it)
            onReturnedAddressConsumed()
        }
    }
    val routeScope = rememberCoroutineScope()
    CheckoutScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::loadLatestCart,
        onPlaceOrder = viewModel::placeOrder,
        onSelectAddress = viewModel::selectAddress,
        onManageAddresses = onManageAddresses,
        onDeliveryInstructionsChange = viewModel::updateDeliveryInstructions,
        onRefreshPreview = viewModel::loadPreview,
        onSelectPaymentMethod = viewModel::selectPaymentMethod,
        onCouponChange = viewModel::updateCouponInput,
        onApplyCoupon = viewModel::applyCoupon,
        onRemoveCoupon = viewModel::removeCoupon,
        onResumePayment = { id -> routeScope.launch { viewModel.resumePayment(id, onResumePayment) } },
    )
}

@Composable
fun CheckoutScreen(
    state: CheckoutUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlaceOrder: () -> Unit,
    onSelectAddress: (Long) -> Unit,
    onManageAddresses: () -> Unit,
    onDeliveryInstructionsChange: (String) -> Unit,
    onRefreshPreview: () -> Unit,
    onSelectPaymentMethod: (PaymentMethod) -> Unit,
    onCouponChange: (String) -> Unit = {},
    onApplyCoupon: () -> Unit = {},
    onRemoveCoupon: () -> Unit = {},
    onResumePayment: (Long) -> Unit = {},
) = BazaarillaTheme {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BazaarillaScreenHeader(
                title = "Checkout",
                navigation = {
                    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = BazaarillaDesign.touchTarget)) {
                        Text("Cart")
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            state.loadError != null -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ErrorContent(state.loadError)
                BazaarillaPrimaryButton(onClick = onRetry, modifier = Modifier.padding(top = BazaarillaDesign.screenInset)) {
                    Text("Retry")
                }
            }
            state.existingOrderId != null -> Column(
                Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Your order has been created.", style = MaterialTheme.typography.titleLarge)
                state.submissionError?.let { ErrorContent(it, Modifier.padding(top = 16.dp)) }
                if (state.existingOrderCanResume && state.existingPaymentMethod != PaymentMethod.CASH_ON_DELIVERY) {
                    BazaarillaPrimaryButton(
                        onClick = { onResumePayment(state.existingOrderId) },
                        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                    ) { Text("Resume payment") }
                }
            }
            state.cart == null || state.cart.items.isEmpty() -> EmptyCartContent(
                onBrowseProducts = onBack,
                modifier = Modifier.padding(innerPadding),
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                BazaarillaPanel(Modifier.fillMaxWidth()) {
                    Box(Modifier.padding(BazaarillaDesign.spacingMedium)) {
                        val preview = state.preview
                        if (preview == null) OrderSummarySection(state.cart)
                        else CheckoutQuoteSection(preview)
                    }
                }
                if (state.isPreviewLoading) CircularProgressIndicator(Modifier.padding(top = 12.dp))
                state.previewError?.let {
                    ErrorContent(it, Modifier.padding(top = 12.dp))
                }
                TextButton(onClick = onRefreshPreview, enabled = !state.isPlacingOrder && !state.isPreviewLoading) {
                    Text("Refresh checkout")
                }
                CheckoutHeading("Promo code")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.couponInput,
                        onValueChange = onCouponChange,
                        label = { Text("Promo code") },
                        singleLine = true,
                        enabled = !state.isPlacingOrder && state.activeCouponCode == null,
                        shape = BazaarillaDesign.controlShape,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.activeCouponCode == null) TextButton(onClick = onApplyCoupon) { Text("Apply") }
                    else TextButton(onClick = onRemoveCoupon) { Text("Remove") }
                }
                state.couponError?.let { ErrorContent(it) }
                CheckoutHeading("Shipping address")
                state.addressError?.let { ErrorContent(it) }
                if (state.addresses.isEmpty()) {
                    Text("No saved addresses.")
                } else {
                    BazaarillaPanel(Modifier.fillMaxWidth().padding(top = BazaarillaDesign.spacingExtraSmall)) {
                        Column(Modifier.selectableGroup()) {
                            state.addresses.forEach { address ->
                                CheckoutAddressOption(
                                    label = "${address.fullName}: ${address.addressLine1}, ${address.city}",
                                    selected = state.selectedAddressId == address.id,
                                    enabled = !state.isPlacingOrder,
                                    onClick = { onSelectAddress(address.id) },
                                )
                            }
                        }
                    }
                }
                BazaarillaSecondaryButton(
                    onClick = onManageAddresses,
                    enabled = !state.isPlacingOrder,
                    borderColor = if (state.isPlacingOrder) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().padding(top = BazaarillaDesign.spacingSmall),
                ) { Text("Manage addresses") }
                OutlinedTextField(
                    value = state.deliveryInstructions,
                    onValueChange = onDeliveryInstructionsChange,
                    label = { Text("Delivery instructions (optional)") },
                    supportingText = { Text("${state.deliveryInstructions.length}/1000") },
                    enabled = !state.isPlacingOrder,
                    shape = BazaarillaDesign.controlShape,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                )
                CheckoutHeading("Payment method")
                val availableMethods = state.preview?.availablePaymentMethods.orEmpty()
                Column(Modifier.selectableGroup()) {
                    listOf(
                        if (state.supplyTaxQa) PaymentMethod.SANDBOX to "Synthetic online payment"
                        else PaymentMethod.RAZORPAY to "Pay Online",
                        PaymentMethod.CASH_ON_DELIVERY to "Cash on Delivery",
                    ).filter { (method, _) -> method.name in availableMethods }
                        .forEach { (method, label) ->
                            val selected = state.selectedPaymentMethod == method
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = BazaarillaDesign.touchTarget)
                                    .selectable(
                                        selected = selected,
                                        enabled = !state.isPlacingOrder,
                                        role = Role.RadioButton,
                                        onClick = { onSelectPaymentMethod(method) },
                                    )
                                    .padding(horizontal = BazaarillaDesign.spacingSmall),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = selected, onClick = null, enabled = !state.isPlacingOrder)
                                Text(label, Modifier.padding(start = BazaarillaDesign.spacingMedium))
                            }
                        }
                }
                state.submissionError?.let {
                    ErrorContent(it, Modifier.padding(top = 16.dp))
                }
                BazaarillaPrimaryButton(
                    onClick = onPlaceOrder,
                    enabled = !state.isPlacingOrder && !state.storeUnavailable && !state.isPreviewLoading &&
                        state.selectedPaymentMethod.name in availableMethods &&
                        state.addresses.any { it.id == state.selectedAddressId } &&
                        (state.preview?.quotedPaymentMethod == null ||
                            state.preview.quotedPaymentMethod == state.selectedPaymentMethod.name),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                ) {
                    if (state.isPlacingOrder) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(BazaarillaDesign.compactIconSize),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text("Place order")
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckoutHeading(label: String) {
    Text(
        label,
        modifier = Modifier.padding(top = 20.dp, bottom = BazaarillaDesign.spacingExtraSmall).semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
}

@Composable
private fun CheckoutAddressOption(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (selected) colors.primaryContainer else colors.surface,
        contentColor = when {
            !enabled -> colors.onSurfaceVariant
            selected -> colors.onPrimaryContainer
            else -> colors.onSurface
        },
        shape = BazaarillaDesign.controlShape,
        border = if (selected) BorderStroke(1.dp, if (enabled) colors.primary else colors.outlineVariant) else null,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BazaarillaDesign.touchTarget)
                .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                .padding(BazaarillaDesign.spacingMedium),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(if (selected) "✓ $label" else label)
        }
    }
}
