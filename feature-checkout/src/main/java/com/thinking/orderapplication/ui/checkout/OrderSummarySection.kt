package com.thinking.orderapplication.ui.checkout

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.Cart

@Composable
fun OrderSummarySection(
    cart: Cart,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text("Order summary", style = MaterialTheme.typography.headlineSmall)
        cart.items.forEach { item ->
            Column(Modifier.padding(top = 14.dp)) {
                Text(item.productName, style = MaterialTheme.typography.titleMedium)
                Text("Quantity: ${item.quantity}")
                Text("Unit price: ${item.price.toPlainString()}")
                Text("Item total: ${item.total.toPlainString()}")
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 18.dp))
        Text(
            text = "Final total: ${cart.totalAmount.toPlainString()}",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
