package com.thinking.orderapplication.ui.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton

@Composable
fun EmptyCartContent(
    onBrowseProducts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Your cart is empty", style = MaterialTheme.typography.headlineSmall)
        BazaarillaPrimaryButton(
            onClick = onBrowseProducts,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text("Browse products")
        }
    }
}
