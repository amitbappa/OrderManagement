package com.thinking.orderapplication.ui.wishlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.WishlistItem

@Composable
fun WishlistItemCard(
    item: WishlistItem,
    isRemoving: Boolean,
    isAddingToCart: Boolean,
    onOpenProduct: () -> Unit,
    onRemove: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProduct),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(item.productName, style = MaterialTheme.typography.titleLarge)
            item.description?.takeIf(String::isNotBlank)?.let {
                Text(it, modifier = Modifier.padding(top = 6.dp))
            }
            Text(
                "Price: ${item.price.toPlainString()}",
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                text = when {
                    !item.active -> "Unavailable"
                    item.inStock -> "In stock: ${item.stock}"
                    else -> "Out of stock"
                },
                color = if (item.active && item.inStock) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
                modifier = Modifier.padding(top = 6.dp),
            )
            Row(Modifier.padding(top = 10.dp)) {
                Button(
                    onClick = onAddToCart,
                    enabled = item.active && item.inStock && !isAddingToCart && !isRemoving,
                ) {
                    Text(if (isAddingToCart) "Adding…" else "Add to cart")
                }
                TextButton(
                    onClick = onRemove,
                    enabled = !isRemoving && !isAddingToCart,
                ) {
                    Text(if (isRemoving) "Removing…" else "Remove")
                }
            }
        }
    }
}
