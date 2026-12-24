package com.thinking.orderapplication.ui.cart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.CartItem
import com.thinking.orderapplication.ui.common.BazaarillaPanel
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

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
    BazaarillaPanel(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(BazaarillaDesign.screenInset)) {
            Text(item.productName, style = MaterialTheme.typography.titleMedium)
            item.variantName?.takeIf { it.isNotBlank() }?.let { variant ->
                Text(variant, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "Unit price: ${item.price.toPlainString()}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = BazaarillaDesign.spacingExtraSmall),
            )
            Text(
                text = "Item total: ${item.total.toPlainString()}",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = BazaarillaDesign.priceSize),
                modifier = Modifier.padding(top = BazaarillaDesign.spacingExtraSmall),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = BazaarillaDesign.spacingMedium),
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
                            modifier = Modifier.size(BazaarillaDesign.iconSize),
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
