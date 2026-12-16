package com.thinking.orderapplication.ui.cart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.core.ui.R
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@Composable
fun QuantitySelector(
    quantity: Int,
    isLoading: Boolean,
    controlsEnabled: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuantityAction(
            symbol = "−",
            label = stringResource(R.string.bazaarilla_decrease_quantity),
            onClick = onDecrease,
            enabled = controlsEnabled && !isLoading && quantity > 1,
        )
        Box(
            modifier = Modifier.defaultMinSize(minWidth = BazaarillaDesign.iconSize),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(BazaarillaDesign.compactIconSize),
                    strokeWidth = 2.dp,
                )
            } else {
                Text(text = quantity.toString(), style = MaterialTheme.typography.labelLarge)
            }
        }
        QuantityAction(
            symbol = "+",
            label = stringResource(R.string.bazaarilla_increase_quantity),
            onClick = onIncrease,
            enabled = controlsEnabled && !isLoading,
        )
    }
}

@Composable
private fun QuantityAction(symbol: String, label: String, onClick: () -> Unit, enabled: Boolean) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .defaultMinSize(minWidth = BazaarillaDesign.touchTarget, minHeight = BazaarillaDesign.touchTarget)
            .semantics { contentDescription = label },
        enabled = enabled,
        shape = BazaarillaDesign.controlShape,
        border = BorderStroke(1.dp, colors.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surfaceVariant,
            contentColor = colors.onSurface,
            disabledContainerColor = colors.surface,
            disabledContentColor = colors.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(BazaarillaDesign.spacingExtraSmall),
    ) {
        Text(symbol, style = MaterialTheme.typography.titleLarge)
    }
}
