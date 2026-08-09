package com.thinking.orderapplication.ui.wishlist

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.ui.common.ErrorContent

@Composable
fun WishlistButtonRoute(
    selectedVariantId: Long?,
    onOpenWishlist: () -> Unit,
    viewModel: ProductWishlistViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Button(
        onClick = { viewModel.toggle(selectedVariantId) },
        enabled = !state.isLoading && !state.isUpdating,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        Text(
            when {
                state.isUpdating -> "Updating wishlist…"
                state.isWishlisted -> "Remove from wishlist"
                else -> "Add to wishlist"
            },
        )
    }
    state.message?.let {
        Text(it)
        androidx.compose.material3.TextButton(onClick = onOpenWishlist) {
            Text("View wishlist")
        }
    }
    state.errorMessage?.let { ErrorContent(it) }
}
