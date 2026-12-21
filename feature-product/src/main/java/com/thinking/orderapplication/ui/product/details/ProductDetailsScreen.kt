package com.thinking.orderapplication.ui.product.details

import androidx.compose.ui.text.style.TextDirection
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.platform.LocalDensity
import com.thinking.orderapplication.ui.common.BazaarillaPanel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductVariant
import com.thinking.orderapplication.domain.model.displayLabel
import com.thinking.orderapplication.domain.model.catalogPrice
import androidx.compose.ui.res.stringResource
import com.thinking.orderapplication.core.ui.R
import com.thinking.orderapplication.feature.product.R as ProductR
import com.thinking.orderapplication.ui.common.CatalogImage
import com.thinking.orderapplication.ui.common.BazaarillaUpdatesAction
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.common.BazaarillaBackAction
import com.thinking.orderapplication.ui.common.BazaarillaFilterChip
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.common.BazaarillaSecondaryButton
import com.thinking.orderapplication.ui.common.LoadingContent
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme

@Composable
fun ProductDetailsRoute(
    imageBaseUrl: String,
    onBack: () -> Unit,
    onViewCart: () -> Unit,
    onOpenWishlist: () -> Unit,
    cartItemCount: Int = 0,
    wishlistContent: @Composable (selectedVariantId: Long?, onOpenWishlist: () -> Unit) -> Unit,
    reviewsContent: @Composable () -> Unit,
    viewModel: ProductDetailsViewModel = hiltViewModel(),
    bazaarilla: Boolean = false,
    modifier: Modifier = Modifier,
    market: Boolean = false,
    onUpdates: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProductDetailsScreen(
        imageBaseUrl = imageBaseUrl,
        state = state,
        onBack = onBack,
        onRetry = viewModel::loadProduct,
        onDecreaseQuantity = viewModel::decreaseQuantity,
        onIncreaseQuantity = viewModel::increaseQuantity,
        onAddToCart = viewModel::addToCart,
        onSelectVariant = viewModel::selectVariant,
        onViewCart = onViewCart,
        onOpenWishlist = onOpenWishlist,
        cartItemCount = cartItemCount,
        wishlistContent = wishlistContent,
        reviewsContent = reviewsContent,
        modifier = modifier,
        bazaarilla = bazaarilla,
        onRetryDisclosures = viewModel::retryDisclosures,
        market = market,
        onUpdates = onUpdates,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsScreen(
    imageBaseUrl: String,
    state: ProductDetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onDecreaseQuantity: () -> Unit,
    onIncreaseQuantity: () -> Unit,
    onAddToCart: () -> Unit,
    onSelectVariant: (Long) -> Unit,
    onViewCart: () -> Unit,
    onOpenWishlist: () -> Unit,
    cartItemCount: Int = 0,
    wishlistContent: @Composable (selectedVariantId: Long?, onOpenWishlist: () -> Unit) -> Unit,
    reviewsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    bazaarilla: Boolean = false,
    onRetryDisclosures: () -> Unit = {},
    market: Boolean = false,
    onUpdates: (() -> Unit)? = null,
) = BazaarillaTheme(enabled = bazaarilla) {
    Scaffold(
        modifier = modifier,
        topBar = {
            if (bazaarilla) BazaarillaScreenHeader(
                title = "Product details",
                reflowTitle = market || onUpdates != null,
                navigation = { BazaarillaBackAction("Back", onBack) },
                actions = {
                    if (onUpdates != null) BazaarillaUpdatesAction(onUpdates)
                    else CartTopBarAction(cartItemCount, onViewCart, bazaarilla = true, inlineBadge = market)
                },
            ) else TopAppBar(
                title = { Text("Product details") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                },
                actions = { CartTopBarAction(cartItemCount, onViewCart) },
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> LoadingContent(Modifier.padding(innerPadding))
            state.errorMessage != null -> DetailsError(
                message = state.errorMessage,
                onRetry = onRetry,
                modifier = Modifier.padding(innerPadding),
                bazaarilla = bazaarilla,
            )
            state.product != null -> ProductContent(
                imageBaseUrl = imageBaseUrl,
                disclosureState = state.disclosures,
                onRetryDisclosures = onRetryDisclosures,
                product = state.product,
                market = market,
                quantity = state.quantity,
                isAddingToCart = state.isAddingToCart,
                addToCartMessage = state.addToCartMessage,
                addToCartError = state.addToCartError,
                selectedVariantId = state.selectedVariantId,
                showCartForConflict = state.showCartForConflict,
                onDecreaseQuantity = onDecreaseQuantity,
                onIncreaseQuantity = onIncreaseQuantity,
                onAddToCart = onAddToCart,
                onSelectVariant = onSelectVariant,
                onViewCart = onViewCart,
                onOpenWishlist = onOpenWishlist,
                wishlistContent = wishlistContent,
                reviewsContent = reviewsContent,
                modifier = Modifier.padding(innerPadding),
                bazaarilla = bazaarilla,
            )
        }
    }
}

@Composable
private fun ProductContent(
    market: Boolean,
    imageBaseUrl: String,
    disclosureState: ProductDisclosureState,
    onRetryDisclosures: () -> Unit,
    product: Product,
    quantity: Int,
    isAddingToCart: Boolean,
    addToCartMessage: String?,
    addToCartError: String?,
    selectedVariantId: Long?,
    showCartForConflict: Boolean,
    onDecreaseQuantity: () -> Unit,
    onIncreaseQuantity: () -> Unit,
    onAddToCart: () -> Unit,
    onSelectVariant: (Long) -> Unit,
    onViewCart: () -> Unit,
    onOpenWishlist: () -> Unit,
    wishlistContent: @Composable (selectedVariantId: Long?, onOpenWishlist: () -> Unit) -> Unit,
    reviewsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    bazaarilla: Boolean,
) {
    val presentation = product.variantPresentation(selectedVariantId)
    val displayedPrice = presentation.price
    val displayedStock = presentation.stock
    val canOrder = presentation.canOrder && disclosureState.permitsPurchase
    val disclosures = (disclosureState as? ProductDisclosureState.Verified)?.fields.orEmpty()
    val sectionSpacing = if (bazaarilla) BazaarillaDesign.spacingMedium else 20.dp
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (bazaarilla) BazaarillaDesign.screenInset else 24.dp),
    ) {
        CatalogImage(
            imageUrl = product.imageUrl,
            baseUrl = imageBaseUrl,
            contentDescription = product.name,
            modifier = Modifier.fillMaxWidth().height(220.dp)
                .then(if (bazaarilla) Modifier.clip(BazaarillaDesign.controlShape) else Modifier),
        )
        Text(
            text = product.name,
            style = if (bazaarilla) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
            fontWeight = if (bazaarilla) FontWeight.SemiBold else FontWeight.Bold,
            modifier = if (bazaarilla) Modifier.padding(top = BazaarillaDesign.spacingMedium) else Modifier,
        )
        Text(
            text = "Price: ${displayedPrice.catalogPrice(product.currency)}",
            style = if (bazaarilla) MaterialTheme.typography.titleLarge.copy(fontSize = BazaarillaDesign.priceSize)
                else MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = if (bazaarilla) BazaarillaDesign.spacingSmall else 16.dp),
        )
        if (product.currency == null) Text(stringResource(R.string.catalog_currency_unknown))
        product.description?.takeIf(String::isNotBlank)?.let { description ->
            HorizontalDivider(Modifier.padding(vertical = sectionSpacing))
            Text("Description", style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = if (bazaarilla) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        HorizontalDivider(Modifier.padding(vertical = sectionSpacing))
        val stack = market && LocalDensity.current.fontScale >= 1.3f
        DetailGroup(market) {
            ProductAttribute(
                label = "Stock quantity",
                value = displayedStock.toString(),
                bazaarilla = bazaarilla,
                stack = stack,
            )
            ProductAttribute(
                label = "Availability",
                value = if (canOrder) "Available" else "Unavailable",
                bazaarilla = bazaarilla,
                stack = stack,
                positive = canOrder,
            )
            ProductAttribute(
                label = "Status",
                value = if (product.active) "Active" else "Inactive",
                bazaarilla = bazaarilla,
                stack = stack,
            )
            product.storeName?.let { ProductAttribute("Store", it, bazaarilla, stack = stack) }
            product.categoryName?.let { ProductAttribute("Category", it, bazaarilla, stack = stack) }
            product.rawProductType?.let { ProductAttribute("Product type", product.productType.displayLabel, bazaarilla, stack = stack) }
        }
        val disclosureLabels = mapOf(
            "packaging" to "Packaging", "processing" to "Processing", "quantity" to "Net quantity",
            "unit" to "Measurement unit", "manufacturer" to "Manufacturer, packer or importer",
            "ingredients" to "Ingredients", "allergens" to "Allergens", "dietaryDeclaration" to "Dietary declaration",
            "consumerCare" to "Consumer care", "disclosures" to "Product declarations",
        )
        if (disclosures.keys.any { it in disclosureLabels }) {
            DetailGroup(market) {
                Text("Reviewed product information", style = MaterialTheme.typography.titleMedium)
                disclosureLabels.forEach { (key, label) ->
                    disclosures[key]?.let { ProductAttribute(label, it, bazaarilla, stack = stack) }
                }
            }
        }
        if (product.selectableVariants.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(vertical = sectionSpacing))
            Text("Choose variant", style = MaterialTheme.typography.titleMedium)
            VariantSelector(
                market = market,
                variants = product.selectableVariants,
                selectedVariantId = selectedVariantId,
                onSelectVariant = onSelectVariant,
                bazaarilla = bazaarilla,
            )
        }
        HorizontalDivider(Modifier.padding(vertical = sectionSpacing))
        when (disclosureState) {
            ProductDisclosureState.Loading -> Text(stringResource(ProductR.string.product_disclosures_checking))
            ProductDisclosureState.Missing -> ErrorContent(stringResource(ProductR.string.product_disclosures_missing))
            ProductDisclosureState.Failed -> {
                ErrorContent(stringResource(ProductR.string.product_disclosures_failed))
                TextButton(onClick = onRetryDisclosures) {
                    Text(stringResource(ProductR.string.product_disclosures_retry))
                }
            }
            is ProductDisclosureState.Verified, ProductDisclosureState.NotApplicable -> Unit
        }
        Text("Quantity", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val decreaseLabel = stringResource(R.string.bazaarilla_decrease_quantity)
            val increaseLabel = stringResource(R.string.bazaarilla_increase_quantity)
            if (bazaarilla) BazaarillaSecondaryButton(
                onDecreaseQuantity, Modifier.semantics { contentDescription = decreaseLabel }, enabled = !isAddingToCart && quantity > 1,
            ) {
                Text("−")
            } else Button(
                onClick = onDecreaseQuantity,
                enabled = !isAddingToCart && quantity > 1,
            ) {
                Text("−")
            }
            Text(
                text = quantity.toString(),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            if (bazaarilla) BazaarillaSecondaryButton(
                onIncreaseQuantity, Modifier.semantics { contentDescription = increaseLabel }, enabled = !isAddingToCart && quantity < displayedStock,
            ) {
                Text("+")
            } else Button(
                onClick = onIncreaseQuantity,
                enabled = !isAddingToCart && quantity < displayedStock,
            ) {
                Text("+")
            }
        }
        addToCartMessage?.let { message ->
            Text(
                text = message,
                color = if (bazaarilla) BazaarillaDesign.statusSuccess else MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 12.dp),
            )
            TextButton(onClick = onViewCart) {
                Text("View cart")
            }
        }
        addToCartError?.let { message ->
            ErrorContent(message, Modifier.padding(top = 12.dp))
            if (showCartForConflict) TextButton(onClick = onViewCart) { Text("Review cart") }
        }
        val purchaseModifier = Modifier.fillMaxWidth().padding(top = BazaarillaDesign.screenInset)
        val purchaseContent: @Composable RowScope.() -> Unit = {
            if (isAddingToCart) CircularProgressIndicator(strokeWidth = 2.dp) else Text("Add to cart")
        }
        if (bazaarilla) BazaarillaPrimaryButton(
            onClick = onAddToCart,
            modifier = purchaseModifier,
            enabled = canOrder && !isAddingToCart,
            content = purchaseContent,
        ) else Button(
            onClick = onAddToCart,
            enabled = canOrder && !isAddingToCart,
            modifier = purchaseModifier,
            content = purchaseContent,
        )
        wishlistContent(selectedVariantId, onOpenWishlist)
        reviewsContent()
    }
}

internal data class VariantPresentation(
    val price: java.math.BigDecimal,
    val stock: Int,
    val canOrder: Boolean,
)

internal fun Product.variantPresentation(selectedVariantId: Long?): VariantPresentation {
    val selected = variants.firstOrNull { it.id == selectedVariantId }
    return VariantPresentation(
        price = selected?.price ?: price,
        stock = selected?.stock ?: stock,
        canOrder = active && available && if (variants.isEmpty()) isInStock else selected?.canOrder == true,
    )
}

@Composable
private fun VariantSelector(
    market: Boolean,
    variants: List<ProductVariant>,
    selectedVariantId: Long?,
    onSelectVariant: (Long) -> Unit,
    bazaarilla: Boolean,
) {
    if (market) {
        FlowRow(
            Modifier.fillMaxWidth().padding(top = BazaarillaDesign.spacingSmall),
            horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
        ) {
            variants.forEach { variant ->
                BazaarillaFilterChip(
                    variant.selectionLabel, variant.id == selectedVariantId, { onSelectVariant(variant.id) },
                    leadingIcon = null, labelDirection = TextDirection.ContentOrLtr,
                )
            }
        }
        return
    }
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(variants, key = ProductVariant::id) { variant ->
            if (bazaarilla) BazaarillaFilterChip(variant.selectionLabel, variant.id == selectedVariantId) { onSelectVariant(variant.id) }
            else FilterChip(
                selected = variant.id == selectedVariantId,
                onClick = { onSelectVariant(variant.id) },
                label = { Text(variant.selectionLabel) },
            )
        }
    }
}

@Composable
private fun ProductAttribute(
    label: String,
    value: String,
    bazaarilla: Boolean,
    positive: Boolean = false,
    stack: Boolean = false,
) {
    val style = if (bazaarilla) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge
    if (stack) {
        Column(Modifier.fillMaxWidth().padding(vertical = BazaarillaDesign.spacingExtraSmall)) {
            Text(label, style = style)
            Text(value, style = style, fontWeight = FontWeight.SemiBold,
                color = if (positive) BazaarillaDesign.statusSuccess else Color.Unspecified)
        }
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, modifier = if (bazaarilla) Modifier.weight(1f).padding(end = BazaarillaDesign.spacingSmall) else Modifier, style = style)
        Text(
            text = value,
            modifier = if (bazaarilla) Modifier.weight(1f) else Modifier,
            style = style,
            fontWeight = FontWeight.SemiBold,
            color = if (bazaarilla && positive) BazaarillaDesign.statusSuccess else Color.Unspecified,
            textAlign = if (bazaarilla) TextAlign.End else null,
        )
    }
}

@Composable
private fun DetailsError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    bazaarilla: Boolean,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ErrorContent(message)
        if (bazaarilla) BazaarillaPrimaryButton(onRetry, Modifier.padding(top = BazaarillaDesign.screenInset)) { Text("Retry") }
        else Button(
            onClick = onRetry,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text("Retry")
        }
    }
}

@Composable
private fun DetailGroup(market: Boolean, content: @Composable () -> Unit) {
    if (market) {
        BazaarillaPanel(Modifier.fillMaxWidth().padding(bottom = BazaarillaDesign.spacingMedium)) {
            Column(Modifier.padding(BazaarillaDesign.spacingMedium)) { content() }
        }
    } else content()
}
