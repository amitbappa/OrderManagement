package com.thinking.orderapplication.ui.order.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.OrderSummary
import com.thinking.orderapplication.ui.order.formatOrderDate
import com.thinking.orderapplication.ui.order.formatOrderStatus
import com.thinking.orderapplication.ui.order.customerFulfillmentLabel
import com.thinking.orderapplication.ui.order.customerDeliveryLabel
import com.thinking.orderapplication.ui.common.paymentMethodLabel
import com.thinking.orderapplication.ui.common.paymentStatusLabel
import com.thinking.orderapplication.ui.common.formatPrice

@Composable
fun OrderHistoryCard(
    order: OrderSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(order.orderNumber, style = MaterialTheme.typography.titleMedium)
            order.storeName?.let { Text(it, modifier = Modifier.padding(top = 4.dp)) }
            Text(
                if (order.orderChannel == com.thinking.orderapplication.config.OrderChannel.FOOD) "Food order" else "Market order",
                modifier = Modifier.padding(top = 4.dp),
            )
            formatOrderDate(order.createdAt)?.let {
                Text(it, modifier = Modifier.padding(top = 4.dp))
            }
            Text(
                text = formatOrderStatus(order.status),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp),
            )
            customerFulfillmentLabel(order.storeFulfillmentStatus, order.mappedStatus)?.let {
                Text("Store progress: $it", modifier = Modifier.padding(top = 6.dp))
            }
            customerDeliveryLabel(order.deliveryStatus)?.let {
                Text("Delivery: $it", modifier = Modifier.padding(top = 6.dp))
            }
            order.paymentMethod?.let {
                Text("Payment: ${paymentMethodLabel(it)}", modifier = Modifier.padding(top = 6.dp))
                Text(paymentStatusLabel(it, order.paymentStatus, order.mappedStatus))
            }
            Text(
                text = "Payable: ${order.payableAmount.formatPrice(order.currency)}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
