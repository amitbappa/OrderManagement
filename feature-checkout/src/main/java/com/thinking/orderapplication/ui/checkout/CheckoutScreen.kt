package com.thinking.orderapplication.ui.checkout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.ui.cart.EmptyCartContent
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.ui.common.formatPrice

@Composable
fun CheckoutRoute(
    onBack: () -> Unit,
    onOrderCreated: (Long, PaymentMethod) -> Unit,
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
            onOrderCreated(event.orderId, event.paymentMethod)
            viewModel.consumeNavigationEvent(event)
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
        onResumePayment = onResumePayment,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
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
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Checkout") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Cart") }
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
                Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) {
                    Text("Retry")
                }
            }
            state.existingOrderId != null -> Column(
                Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Your order has been created.", style = MaterialTheme.typography.titleLarge)
                state.submissionError?.let { ErrorContent(it, Modifier.padding(top = 16.dp)) }
                if (state.existingPaymentMethod != PaymentMethod.CASH_ON_DELIVERY) {
                    Button(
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
                state.preview?.let { preview ->
                    preview.storeName?.let { Text(it, style = androidx.compose.material3.MaterialTheme.typography.titleLarge) }
                    preview.storeAvailability?.let { availability ->
                        Text(
                            if (availability.available) "Open now" else availability.customerMessage,
                            color = if (availability.available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    preview.deliveryProviderName?.let { Text("Delivery by $it") }
                    val price = preview.priceBreakdown
                    val currency = preview.currency
                    Text("Items subtotal: ${price.itemTotal.add(price.optionTotal).formatPrice(currency)}", modifier = Modifier.padding(top = 8.dp))
                    preview.appliedPromotion?.let {
                        Text("Promo ${it.code}: -${price.discount.formatPrice(currency)}")
                        Text("Coupon ${it.code} applied")
                    }
                    Text("Discounted subtotal: ${price.discountedMerchandiseSubtotal.formatPrice(currency)}")
                    Text("Total tax included in the payable: ${price.tax.formatPrice(currency)}")
                    preview.supplyTax?.let { supply ->
                        Text("Merchandise tax: ${supply.merchandiseTax.formatPrice(currency)}")
                        supply.platformFeeTax?.let { Text("Platform fee tax: ${it.formatPrice(currency)}") }
                        supply.deliveryTax?.let { Text("Delivery tax: ${it.formatPrice(currency)}") }
                        Text("Merchandise tax is part of total tax and is not added again.")
                        supply.lines.forEach { line ->
                            val name = preview.items.firstOrNull { it.productId == line.productId }?.productName
                                ?: "Product ${line.productId}"
                            val basis = when (line.pricingBasis) {
                                "INCLUSIVE" -> "tax-inclusive price"
                                "EXCLUSIVE" -> "tax-exclusive price"
                                else -> "pricing basis unavailable"
                            }
                            Text("$name · $basis · ${line.treatment.replace('_', ' ')} · tax ${line.tax.formatPrice(currency)}")
                        }
                    }
                    Text("Delivery fee: ${price.deliveryFee.formatPrice(currency)}")
                    Text("Platform fee: ${price.platformFee.formatPrice(currency)}")
                    if (price.handlingFee.signum() > 0) {
                        Text("Legacy handling fee: ${price.handlingFee.formatPrice(currency)}")
                    }
                    Text("Total: ${price.payableAmount.formatPrice(currency)}", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
                } ?: OrderSummarySection(state.cart)
                if (state.isPreviewLoading) CircularProgressIndicator(Modifier.padding(top = 12.dp))
                state.previewError?.let {
                    ErrorContent(it, Modifier.padding(top = 12.dp))
                }
                TextButton(onClick = onRefreshPreview, enabled = !state.isPlacingOrder && !state.isPreviewLoading) {
                    Text("Refresh checkout")
                }
                Text("Promo code", style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.couponInput,
                        onValueChange = onCouponChange,
                        label = { Text("Promo code") },
                        singleLine = true,
                        enabled = !state.isPlacingOrder && state.activeCouponCode == null,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.activeCouponCode == null) TextButton(onClick = onApplyCoupon) { Text("Apply") }
                    else TextButton(onClick = onRemoveCoupon) { Text("Remove") }
                }
                state.couponError?.let { ErrorContent(it) }
                Text("Shipping address", modifier = Modifier.padding(top = 20.dp))
                state.addressError?.let { ErrorContent(it) }
                if (state.addresses.isEmpty()) {
                    Text("No saved addresses.")
                } else state.addresses.forEach { address ->
                    TextButton(onClick = { onSelectAddress(address.id) }, enabled = !state.isPlacingOrder) {
                        Text((if (state.selectedAddressId == address.id) "✓ " else "") + "${address.fullName}: ${address.addressLine1}, ${address.city}")
                    }
                }
                Button(onClick = onManageAddresses, enabled = !state.isPlacingOrder, modifier = Modifier.fillMaxWidth()) { Text("Manage addresses") }
                OutlinedTextField(
                    value = state.deliveryInstructions,
                    onValueChange = onDeliveryInstructionsChange,
                    label = { Text("Delivery instructions (optional)") },
                    supportingText = { Text("${state.deliveryInstructions.length}/1000") },
                    enabled = !state.isPlacingOrder,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                )
                Text(
                    "Payment method",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 20.dp),
                )
                val availableMethods = state.preview?.availablePaymentMethods.orEmpty()
                listOf(
                    if (state.supplyTaxQa) PaymentMethod.SANDBOX to "Synthetic online payment"
                    else PaymentMethod.RAZORPAY to "Pay Online",
                    PaymentMethod.CASH_ON_DELIVERY to "Cash on Delivery",
                ).filter { (method, _) -> method.name in availableMethods }
                    .forEach { (method, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = state.selectedPaymentMethod == method,
                                onClick = { onSelectPaymentMethod(method) },
                                enabled = !state.isPlacingOrder,
                            )
                            Text(label)
                        }
                    }
                state.submissionError?.let {
                    ErrorContent(it, Modifier.padding(top = 16.dp))
                }
                Button(
                    onClick = onPlaceOrder,
                    enabled = !state.isPlacingOrder && !state.storeUnavailable && !state.isPreviewLoading &&
                        state.selectedPaymentMethod.name in availableMethods &&
                        (state.preview?.quotedPaymentMethod == null ||
                            state.preview.quotedPaymentMethod == state.selectedPaymentMethod.name),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                ) {
                    if (state.isPlacingOrder) {
                        CircularProgressIndicator(strokeWidth = 2.dp)
                    } else {
                        Text("Place order")
                    }
                }
            }
        }
    }
}
