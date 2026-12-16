package com.thinking.orderapplication.ui.checkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.CheckoutPreview
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.ui.common.formatPrice
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@Composable
fun OrderSummarySection(
    cart: Cart,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text("Order summary", style = MaterialTheme.typography.titleLarge)
        cart.items.forEach { item ->
            Column(Modifier.padding(top = 14.dp)) {
                Text(item.productName, style = MaterialTheme.typography.titleMedium)
                Text("Quantity: ${item.quantity}")
                Text("Unit price: ${item.price.toPlainString()}")
                Text("Item total: ${item.total.toPlainString()}")
            }
        }
        CheckoutTotal("Cart subtotal: ${cart.totalAmount.toPlainString()}")
        Text("Awaiting checkout quote", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun CheckoutQuoteSection(preview: CheckoutPreview) {
    val price = preview.priceBreakdown
    val currency = preview.currency
    Column(verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall)) {
        preview.storeName?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
        preview.storeAvailability?.let { availability ->
            Text(
                text = if (availability.available) "Open now" else availability.customerMessage,
                style = MaterialTheme.typography.labelLarge,
                color = if (availability.available) BazaarillaDesign.statusSuccess else MaterialTheme.colorScheme.error,
            )
        }
        preview.deliveryProviderName?.let {
            Text("Delivery by $it", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            "Items subtotal: ${price.itemTotal.add(price.optionTotal).formatPrice(currency)}",
            Modifier.padding(top = BazaarillaDesign.spacingExtraSmall),
        )
        preview.appliedPromotion?.let {
            Text("Promo ${it.code}: -${price.discount.formatPrice(currency)}")
            Text("Coupon ${it.code} applied")
        }
        Text("Discounted subtotal: ${price.discountedMerchandiseSubtotal.formatPrice(currency)}")
        Text("Total tax included in the payable: ${price.tax.formatPrice(currency)}")
        preview.supplyTax?.let { supply ->
            val taxSurface = when (preview.storeType) {
                StoreType.MARKET, StoreType.GROCERY, StoreType.MEAT_SHOP, StoreType.FISH_MARKET ->
                    BazaarillaDesign.marketSupportingSurface
                StoreType.RESTAURANT, StoreType.UNKNOWN -> MaterialTheme.colorScheme.surfaceVariant
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = BazaarillaDesign.controlShape,
                color = taxSurface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Column(
                    modifier = Modifier.padding(BazaarillaDesign.spacingSmall),
                    verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall),
                ) {
                    Text("Merchandise tax: ${supply.merchandiseTax.formatPrice(currency)}")
                    supply.platformFeeTax?.let { Text("Platform fee tax: ${it.formatPrice(currency)}") }
                    supply.deliveryTax?.let { Text("Delivery tax: ${it.formatPrice(currency)}") }
                    Text("Merchandise tax is part of total tax and is not added again.")
                    supply.lines.forEach { line ->
                        val name = preview.items.firstOrNull { it.productId == line.productId }?.productName
                            ?: "Product ${line.productId}"
                        val basis = when (line.pricingBasis) {
                            "INCLUSIVE" -> "tax-inclusive price"
                            "EXCLUSIVE" -> "tax-exclusive price"
                            else -> "pricing basis unavailable"
                        }
                        Text("$name · $basis · ${line.treatment.replace('_', ' ')} · tax ${line.tax.formatPrice(currency)}")
                    }
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(top = BazaarillaDesign.spacingExtraSmall),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        Text("Delivery fee: ${price.deliveryFee.formatPrice(currency)}")
        Text("Platform fee: ${price.platformFee.formatPrice(currency)}")
        if (price.handlingFee.signum() > 0) {
            Text("Legacy handling fee: ${price.handlingFee.formatPrice(currency)}")
        }
        CheckoutTotal("Total: ${price.payableAmount.formatPrice(currency)}")
    }
}

@Composable
private fun CheckoutTotal(text: String) {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = BazaarillaDesign.spacingSmall),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
    Text(text, style = MaterialTheme.typography.titleLarge.copy(fontSize = BazaarillaDesign.priceSize))
}
