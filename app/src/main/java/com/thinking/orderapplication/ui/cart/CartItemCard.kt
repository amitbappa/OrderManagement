package com.thinking.orderapplication.ui.cart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.CartItem

@Composable
fun CartItemCard(
    item: CartItem,
    isUpdating: Boolean,
    isRemoving: Boolean,
    controlsEnabled: Boolean,
    onQuantityChange: (Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(item.productName, style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Unit price: ${item.price.toPlainString()}",
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                text = "Item total: ${item.total.toPlainString()}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuantitySelector(
                    quantity = item.quantity,
                    isLoading = isUpdating,
                    controlsEnabled = controlsEnabled,
                    onDecrease = { onQuantityChange(item.quantity - 1) },
                    onIncrease = { onQuantityChange(item.quantity + 1) },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onRemove,
                    enabled = controlsEnabled && !isUpdating && !isRemoving,
                ) {
                    if (isRemoving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text("Remove")
                    }
                }
            }
        }
    }
}
