package com.thinking.orderapplication.ui.wishlist

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.common.BazaarillaSecondaryButton
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import androidx.compose.ui.graphics.Color

@Composable
fun WishlistButtonRoute(
    selectedVariantId: Long?,
    onOpenWishlist: () -> Unit,
    viewModel: ProductWishlistViewModel = hiltViewModel(),
    bazaarilla: Boolean = false,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state.isUnavailable) {
        state.errorMessage?.let { ErrorContent(it) }
        TextButton(onClick = viewModel::refresh, enabled = !state.isLoading) {
            Text("Retry wishlist")
        }
        return
    }

    val label = when {
        state.isUpdating -> "Updating wishlist…"
        state.isWishlisted -> "Remove from wishlist"
        else -> "Add to wishlist"
    }
    val enabled = !state.isLoading && !state.isUpdating
    val modifier = Modifier.fillMaxWidth().padding(top = BazaarillaDesign.spacingMedium)
    val toggle = { viewModel.toggle(selectedVariantId) }
    if (bazaarilla) BazaarillaSecondaryButton(toggle, modifier, enabled) { Text(label) }
    else Button(toggle, modifier, enabled) { Text(label) }
    state.message?.let {
        Text(it, color = if (bazaarilla) BazaarillaDesign.statusSuccess else Color.Unspecified)
        TextButton(onClick = onOpenWishlist) {
            Text("View wishlist")
        }
    }
    state.errorMessage?.let { ErrorContent(it) }
}
