package com.thinking.orderapplication.ui.product.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.ui.common.CatalogImage
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@Composable
fun ProductCard(
    product: Product,
    imageBaseUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    // Summary cards may supply authoritative server price/merchant/availability presentation.
    summary: (@Composable () -> Unit)? = null,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        if (compact) {
            Row(
                Modifier.fillMaxWidth().padding(BazaarillaDesign.spacingSmall),
                horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingMedium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CatalogImage(
                    imageUrl = product.imageUrl,
                    baseUrl = imageBaseUrl,
                    contentDescription = product.name,
                    modifier = Modifier.size(86.dp).clip(BazaarillaDesign.controlShape),
                )
                ProductCardDetails(product, summary, Modifier.weight(1f), compact = true)
            }
        } else {
            CatalogImage(
                imageUrl = product.imageUrl,
                baseUrl = imageBaseUrl,
                contentDescription = product.name,
                modifier = Modifier.fillMaxWidth().height(150.dp),
            )
            ProductCardDetails(product, summary, Modifier.padding(16.dp))
        }
    }
}

@Composable
private fun ProductCardDetails(
    product: Product,
    summary: (@Composable () -> Unit)?,
    modifier: Modifier,
    compact: Boolean = false,
) {
    Column(modifier) {
        Text(
            text = product.name,
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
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
