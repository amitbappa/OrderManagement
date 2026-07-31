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
            formatOrderDate(order.createdAt)?.let {
                Text(it, modifier = Modifier.padding(top = 4.dp))
            }
            Text(
                text = formatOrderStatus(order.status),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = "Total: ${order.totalAmount.toPlainString()}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
