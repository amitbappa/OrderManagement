package com.thinking.orderapplication.ui.product.list

import androidx.compose.ui.text.style.TextDirection
import com.thinking.orderapplication.domain.model.catalogPrice
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.ui.common.CatalogImage
import com.thinking.orderapplication.ui.common.BazaarillaOutlinedAction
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
    bazaarilla: Boolean = false,
    verifiedCurrency: String? = null,
    market: Boolean = false,
    combinedFallback: Boolean = false,
) {
    if (bazaarilla) {
        BazaarillaOutlinedAction(onClick, modifier.fillMaxWidth(), BazaarillaDesign.cardShape) {
            if (compact) {
                BoxWithConstraints(Modifier.fillMaxWidth().padding(6.dp)) {
                    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                    if (maxWidth >= 260.dp * scale) {
                        Row(horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall), verticalAlignment = Alignment.CenterVertically) {
                            CatalogImage(product.imageUrl, imageBaseUrl, product.name,
                                Modifier.width(90.dp).height(76.dp).clip(BazaarillaDesign.controlShape))
                            ProductCardDetails(product, summary, Modifier.weight(1f), compact = true,
                                bazaarilla = true, verifiedCurrency = verifiedCurrency, market = market)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall)) {
                            CatalogImage(product.imageUrl, imageBaseUrl, product.name,
                                Modifier.fillMaxWidth().height(112.dp).clip(BazaarillaDesign.controlShape))
                            ProductCardDetails(product, summary, Modifier.padding(BazaarillaDesign.spacingExtraSmall),
                                compact = true, bazaarilla = true, verifiedCurrency = verifiedCurrency, market = market)
                        }
                    }
                }
            } else {
                Column(
                    Modifier.padding(BazaarillaDesign.spacingSmall),
                    verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
                ) {
                    CatalogImage(product.imageUrl, imageBaseUrl, product.name,
                        Modifier.fillMaxWidth().height(144.dp).clip(BazaarillaDesign.controlShape))
                    ProductCardDetails(product, summary, Modifier.padding(BazaarillaDesign.spacingExtraSmall),
                        bazaarilla = true, verifiedCurrency = verifiedCurrency, market = market)
                }
            }
        }
        return
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = if (combinedFallback) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            else CardDefaults.cardColors(),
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
            ProductCardDetails(product, summary, Modifier.padding(16.dp), combinedFallback = combinedFallback)
        }
    }
}

@Composable
private fun ProductCardDetails(
    product: Product,
    summary: (@Composable () -> Unit)?,
    modifier: Modifier,
    compact: Boolean = false,
    bazaarilla: Boolean = false,
    verifiedCurrency: String? = null,
    market: Boolean = false,
    combinedFallback: Boolean = false,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (bazaarilla && compact) 2.dp else if (bazaarilla) BazaarillaDesign.spacingExtraSmall else 0.dp)) {
        Text(
            text = product.name,
            style = if (compact || bazaarilla) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        product.description?.takeIf(String::isNotBlank)?.let { description ->
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (bazaarilla) Int.MAX_VALUE else 2,
                overflow = if (bazaarilla) TextOverflow.Clip else TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = if (bazaarilla) 0.dp else 6.dp),
            )
        }
        if (summary != null) summary() else {
            val variant = product.initialVariant()
            val available = product.available && if (product.variants.isEmpty()) product.isInStock else variant?.canOrder == true
            val price = "Price: ${(variant?.price ?: product.price).catalogPrice(verifiedCurrency)}"
            val stock = if (available) "In stock: ${variant?.stock ?: product.stock}" else "Out of stock"
            if (bazaarilla) {
                FlowRow(
                    Modifier.fillMaxWidth().padding(top = BazaarillaDesign.spacingSmall),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(price, style = MaterialTheme.typography.titleLarge.copy(fontSize = BazaarillaDesign.priceSize),
                        color = MaterialTheme.colorScheme.primary)
                    Text(stock, style = MaterialTheme.typography.labelLarge,
                        color = if (available) BazaarillaDesign.statusSuccess else MaterialTheme.colorScheme.error)
                }
            } else if (combinedFallback) {
                FlowRow(Modifier.fillMaxWidth().padding(top = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall)) {
                    Text(price, style = MaterialTheme.typography.titleMedium)
                    Text(stock, style = MaterialTheme.typography.labelLarge,
                        color = if (available) BazaarillaDesign.statusSuccess else MaterialTheme.colorScheme.error)
                }
            } else Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = price,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stock,
                    color = if (product.isInStock) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            variant?.let {
                val label = MaterialTheme.typography.labelMedium
                Text(it.displayLabel, style = if (market) label.copy(textDirection = TextDirection.ContentOrLtr) else label)
            }
            product.categoryName?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
        }
    }
}
