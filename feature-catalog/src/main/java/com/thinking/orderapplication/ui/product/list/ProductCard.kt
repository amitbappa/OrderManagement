package com.thinking.orderapplication.ui.product.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.ui.common.CatalogImage

@Composable
fun ProductCard(
    product: Product,
    imageBaseUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    // Summary cards may supply authoritative server price/merchant/availability presentation.
    summary: (@Composable () -> Unit)? = null,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        CatalogImage(
            imageUrl = product.imageUrl,
            baseUrl = imageBaseUrl,
            contentDescription = product.name,
            modifier = Modifier.fillMaxWidth().height(150.dp),
        )
        Column(Modifier.padding(16.dp)) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            product.description?.takeIf(String::isNotBlank)?.let { description ->
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (summary != null) summary() else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Price: ${(product.initialVariant()?.price ?: product.price).toPlainString()}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = if (product.available && if (product.variants.isEmpty()) {
                                product.isInStock
                            } else {
                                product.initialVariant()?.canOrder == true
                            }
                        ) {
                            "In stock: ${product.initialVariant()?.stock ?: product.stock}"
                        } else {
                            "Out of stock"
                        },
                        color = if (product.isInStock) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                product.initialVariant()?.let { variant ->
                    Text(variant.displayLabel, style = MaterialTheme.typography.labelMedium)
                }
                product.categoryName?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
}
