package com.thinking.orderapplication.ui.checkout

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.ui.common.formatPrice
import com.thinking.orderapplication.ui.common.paymentMethodLabel
import com.thinking.orderapplication.ui.common.paymentStatusLabel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun OrderConfirmationRoute(
    onContinueShopping: () -> Unit,
    onViewOrder: (Long) -> Unit,
    viewModel: CheckoutViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(onBack = onContinueShopping)
    val order = state.createdOrder ?: return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text("Order placed", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Order number: ${order.orderNumber}",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 20.dp),
        )
        Text("Order ID: ${order.id}", modifier = Modifier.padding(top = 8.dp))
        Text("Status: ${order.status}", modifier = Modifier.padding(top = 6.dp))
        order.paymentMethod?.let {
            Text("Payment: ${paymentMethodLabel(it)}", modifier = Modifier.padding(top = 6.dp))
            Text(paymentStatusLabel(it, order.paymentStatus, order.mappedStatus))
        }
        order.storeName?.let { Text("Store: $it", modifier = Modifier.padding(top = 6.dp)) }
        Text(
            if (order.orderChannel == com.thinking.orderapplication.config.OrderChannel.FOOD) "Food order" else "Market order",
            modifier = Modifier.padding(top = 6.dp),
        )
        order.createdAt?.let {
            Text("Created: $it", modifier = Modifier.padding(top = 6.dp))
        }
        HorizontalDivider(Modifier.padding(vertical = 20.dp))
        order.items.forEach { item ->
            Column(Modifier.padding(bottom = 14.dp)) {
                Text(item.productName, style = MaterialTheme.typography.titleMedium)
                Text("Quantity: ${item.quantity}")
                Text("Unit price: ${item.price.toPlainString()}")
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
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
        Text(
            text = "Total: ${(price?.payableAmount ?: order.totalAmount).formatPrice(order.currency)}",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Button(
            onClick = { onViewOrder(order.id) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp),
        ) {
            Text("View order details")
        }
        Button(
            onClick = onContinueShopping,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
        ) {
            Text("Continue shopping")
        }
    }
}
