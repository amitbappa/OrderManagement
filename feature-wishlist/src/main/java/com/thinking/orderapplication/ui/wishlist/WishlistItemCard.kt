package com.thinking.orderapplication.ui.wishlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.WishlistItem
import com.thinking.orderapplication.ui.common.formatPrice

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
    val presentation = item.presentation()
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProduct),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
            Text(
                text = item.productName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            presentation.variantName?.let {
                Text(
                    text = "Variant · $it",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item.description?.takeIf(String::isNotBlank)?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = presentation.price.formatPrice("INR"),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = presentation.availabilityText,
                style = MaterialTheme.typography.labelMedium,
                color = if (presentation.canAddToCart) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onRemove,
                    enabled = !isRemoving && !isAddingToCart,
                ) {
                    Text(if (isRemoving) "Removing…" else "Remove")
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onAddToCart,
                    enabled = presentation.canAddToCart && !isAddingToCart && !isRemoving,
                ) {
                    Text(if (isAddingToCart) "Adding…" else "Add to cart")
                }
            }
        }
    }
}

internal data class WishlistItemPresentation(
    val variantName: String?,
    val price: java.math.BigDecimal,
    val availabilityText: String,
    val canAddToCart: Boolean,
)

internal fun WishlistItem.presentation(): WishlistItemPresentation {
    val canAddToCart = active && available && inStock
    return WishlistItemPresentation(
        variantName = selectedVariantName,
        price = price,
        availabilityText = when {
            !active || !available -> "Unavailable"
            inStock -> "In stock · $stock"
            else -> "Out of stock"
        },
        canAddToCart = canAddToCart,
    )
}
