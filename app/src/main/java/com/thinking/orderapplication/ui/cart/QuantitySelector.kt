package com.thinking.orderapplication.ui.cart

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onDecrease,
            enabled = controlsEnabled && !isLoading && quantity > 1,
        ) {
            Text("−")
        }
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                strokeWidth = 2.dp,
            )
        } else {
            Text(
                text = quantity.toString(),
                modifier = Modifier,
            )
        }
        Button(
            onClick = onIncrease,
            enabled = controlsEnabled && !isLoading,
        ) {
            Text("+")
        }
    }
}
