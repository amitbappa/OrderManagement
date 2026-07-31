package com.thinking.orderapplication.ui.product.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.review.ReviewsSectionRoute
import com.thinking.orderapplication.ui.wishlist.WishlistButtonRoute

@Composable
fun ProductDetailsRoute(
    onBack: () -> Unit,
    onViewCart: () -> Unit,
    onOpenWishlist: () -> Unit,
    viewModel: ProductDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProductDetailsScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::loadProduct,
        onDecreaseQuantity = viewModel::decreaseQuantity,
        onIncreaseQuantity = viewModel::increaseQuantity,
        onAddToCart = viewModel::addToCart,
        onViewCart = onViewCart,
        onOpenWishlist = onOpenWishlist,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsScreen(
    state: ProductDetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onDecreaseQuantity: () -> Unit,
    onIncreaseQuantity: () -> Unit,
    onAddToCart: () -> Unit,
    onViewCart: () -> Unit,
    onOpenWishlist: () -> Unit,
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
                product = state.product,
                quantity = state.quantity,
                isAddingToCart = state.isAddingToCart,
                addToCartMessage = state.addToCartMessage,
                addToCartError = state.addToCartError,
                onDecreaseQuantity = onDecreaseQuantity,
                onIncreaseQuantity = onIncreaseQuantity,
                onAddToCart = onAddToCart,
                onViewCart = onViewCart,
                onOpenWishlist = onOpenWishlist,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun ProductContent(
    product: Product,
    quantity: Int,
    isAddingToCart: Boolean,
    addToCartMessage: String?,
    addToCartError: String?,
    onDecreaseQuantity: () -> Unit,
    onIncreaseQuantity: () -> Unit,
    onAddToCart: () -> Unit,
    onViewCart: () -> Unit,
    onOpenWishlist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text(
            text = product.name,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Price: ${product.price.toPlainString()}",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 16.dp),
        )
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
            value = product.stock.toString(),
        )
        ProductAttribute(
            label = "Availability",
            value = if (product.isInStock) "In stock" else "Out of stock",
        )
        ProductAttribute(
            label = "Status",
            value = if (product.active) "Active" else "Inactive",
        )
        HorizontalDivider(Modifier.padding(vertical = 20.dp))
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
                enabled = !isAddingToCart && quantity < product.stock,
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
        }
        Button(
            onClick = onAddToCart,
            enabled = product.active && product.isInStock && !isAddingToCart,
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
        WishlistButtonRoute(onOpenWishlist = onOpenWishlist)
        ReviewsSectionRoute()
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
