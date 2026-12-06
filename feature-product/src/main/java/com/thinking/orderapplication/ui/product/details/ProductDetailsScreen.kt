package com.thinking.orderapplication.ui.product.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.thinking.orderapplication.ui.common.CatalogImage
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.common.ErrorContent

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
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val disclosures by androidx.compose.runtime.key(state.product?.id, state.selectedVariantId) {
        androidx.compose.runtime.produceState<Map<String, String>?>(null) {
            if (state.product != null) value = viewModel.verifiedDisclosures(state.selectedVariantId)
        }
    }

    ProductDetailsScreen(
        imageBaseUrl = imageBaseUrl,
        state = state,
        disclosures = disclosures.orEmpty(),
        complianceUnavailable = state.selectedVariantId != null && disclosures?.isEmpty() == true,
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
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsScreen(
    imageBaseUrl: String,
    state: ProductDetailsUiState,
    disclosures: Map<String, String> = emptyMap(),
    complianceUnavailable: Boolean = false,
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
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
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
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            state.errorMessage != null -> DetailsError(
                message = state.errorMessage,
                onRetry = onRetry,
                modifier = Modifier.padding(innerPadding),
            )
            state.product != null -> ProductContent(
                imageBaseUrl = imageBaseUrl,
                disclosures = disclosures,
                complianceUnavailable = complianceUnavailable,
                product = state.product,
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
            )
        }
    }
}

@Composable
private fun ProductContent(
    imageBaseUrl: String,
    disclosures: Map<String, String>,
    complianceUnavailable: Boolean,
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
) {
    val presentation = product.variantPresentation(selectedVariantId)
    val displayedPrice = presentation.price
    val displayedStock = presentation.stock
    val canOrder = presentation.canOrder && !complianceUnavailable
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        CatalogImage(
            imageUrl = product.imageUrl,
            baseUrl = imageBaseUrl,
            contentDescription = product.name,
            modifier = Modifier.fillMaxWidth().height(220.dp),
        )
        Text(
            text = product.name,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Price: ${displayedPrice.catalogPrice(product.currency)}",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 16.dp),
        )
        if (product.currency == null) Text(stringResource(R.string.catalog_currency_unknown))
        product.description?.takeIf(String::isNotBlank)?.let { description ->
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Description", style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        HorizontalDivider(Modifier.padding(vertical = 20.dp))
        ProductAttribute(
            label = "Stock quantity",
            value = displayedStock.toString(),
        )
        ProductAttribute(
            label = "Availability",
            value = if (canOrder) "Available" else "Unavailable",
        )
        ProductAttribute(
            label = "Status",
            value = if (product.active) "Active" else "Inactive",
        )
        product.storeName?.let { ProductAttribute("Store", it) }
        product.categoryName?.let { ProductAttribute("Category", it) }
        product.rawProductType?.let { ProductAttribute("Product type", product.productType.displayLabel) }
        val disclosureLabels = mapOf(
            "packaging" to "Packaging", "processing" to "Processing", "quantity" to "Net quantity",
            "unit" to "Measurement unit", "manufacturer" to "Manufacturer, packer or importer",
            "ingredients" to "Ingredients", "allergens" to "Allergens", "dietaryDeclaration" to "Dietary declaration",
            "consumerCare" to "Consumer care", "disclosures" to "Product declarations",
        )
        if (disclosures.keys.any { it in disclosureLabels }) {
            Text("Reviewed product information", style = MaterialTheme.typography.titleMedium)
            disclosureLabels.forEach { (key, label) -> disclosures[key]?.let { ProductAttribute(label, it) } }
        }
        if (product.selectableVariants.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text("Choose variant", style = MaterialTheme.typography.titleMedium)
            VariantSelector(
                variants = product.selectableVariants,
                selectedVariantId = selectedVariantId,
                onSelectVariant = onSelectVariant,
            )
        }
        HorizontalDivider(Modifier.padding(vertical = 20.dp))
        if (complianceUnavailable) {
            ErrorContent("The selected variant cannot be sold.")
        }
        Text("Quantity", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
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
            Button(
                onClick = onIncreaseQuantity,
                enabled = !isAddingToCart && quantity < displayedStock,
            ) {
                Text("+")
            }
        }
        addToCartMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.primary,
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
        Button(
            onClick = onAddToCart,
            enabled = canOrder && !isAddingToCart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
        ) {
            if (isAddingToCart) {
                CircularProgressIndicator(strokeWidth = 2.dp)
            } else {
                Text("Add to cart")
            }
        }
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
    variants: List<ProductVariant>,
    selectedVariantId: Long?,
    onSelectVariant: (Long) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(variants, key = ProductVariant::id) { variant ->
            FilterChip(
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
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun DetailsError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ErrorContent(message)
        Button(
            onClick = onRetry,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text("Retry")
        }
    }
}
