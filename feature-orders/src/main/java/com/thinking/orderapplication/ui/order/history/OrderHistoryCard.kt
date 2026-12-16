package com.thinking.orderapplication.ui.order.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.ui.common.BazaarillaPanel
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.OrderSummary
import com.thinking.orderapplication.ui.order.formatOrderDate
import com.thinking.orderapplication.ui.order.formatOrderStatus
import com.thinking.orderapplication.ui.order.customerFulfillmentLabel
import com.thinking.orderapplication.ui.order.customerDeliveryLabel
import com.thinking.orderapplication.ui.common.paymentMethodLabel
import com.thinking.orderapplication.ui.common.paymentStatusLabel
import com.thinking.orderapplication.ui.common.formatPrice
import com.thinking.orderapplication.ui.common.CustomerLeadingIcon

@Composable
fun OrderHistoryCard(
    order: OrderSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    customerStyle: Boolean = false,
) {
    if (customerStyle) {
        CustomerOrderCard(order = order, onClick = onClick, modifier = modifier)
        return
    }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerOrderCard(
    order: OrderSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val statusLabel = formatOrderStatus(order.status)
    val statusVisual = order.mappedStatus.visual()
    val progress = customerDeliveryLabel(order.deliveryStatus)
        ?: customerFulfillmentLabel(order.storeFulfillmentStatus, order.mappedStatus)
    BazaarillaPanel(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().semantics {
            onClick(label = "Open ${order.orderNumber}", action = null)
        },
    ) {
        Row(
            Modifier.padding(BazaarillaDesign.spacingMedium),
            horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
        ) {
            CustomerLeadingIcon(
                imageVector = statusVisual.icon,
                contentDescription = null,
                tint = statusVisual.tint,
                containerColor = statusVisual.container,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall),
                ) {
                    Text(
                        text = order.orderNumber,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(end = BazaarillaDesign.spacingSmall),
                    )
                    Text(
                        text = order.payableAmount.formatPrice(order.currency),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = BazaarillaDesign.priceSize,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
                Text(
                    text = order.storeName ?: if (order.orderChannel == OrderChannel.FOOD) {
                        "Food order"
                    } else {
                        "Market order"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = statusVisual.tint, fontWeight = FontWeight.SemiBold)) {
                            append(statusLabel)
                        }
                        progress?.let { append(" · $it") }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                formatOrderDate(order.createdAt)?.let { date ->
                    Text(date, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
                if (order.paymentMethod != null || order.paymentStatus != null) {
                    Text(
                        "Payment: ${paymentMethodLabel(order.paymentMethod)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        paymentStatusLabel(order.paymentMethod, order.paymentStatus, order.mappedStatus),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(BazaarillaDesign.iconSize),
                tint = colors.onSurfaceVariant,
            )
        }
    }
}

private data class OrderStatusVisual(
    val icon: ImageVector,
    val tint: Color,
    val container: Color,
)

@Composable
private fun OrderStatus.visual(): OrderStatusVisual = when (this) {
    OrderStatus.CREATED, OrderStatus.CONFIRMED -> OrderStatusVisual(
        Icons.Filled.DateRange,
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.primaryContainer,
    )
    OrderStatus.SHIPPED -> OrderStatusVisual(
        Icons.AutoMirrored.Filled.Send,
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.primaryContainer,
    )
    OrderStatus.DELIVERED -> OrderStatusVisual(
        Icons.Filled.CheckCircle,
        BazaarillaDesign.statusSuccess,
        BazaarillaDesign.marketSupportingSurface,
    )
    OrderStatus.CANCELLED -> OrderStatusVisual(
        Icons.Filled.Close,
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.surfaceVariant,
    )
    OrderStatus.UNKNOWN -> OrderStatusVisual(
        Icons.Filled.Info,
        MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.colorScheme.surfaceVariant,
    )
}
