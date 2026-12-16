package com.thinking.orderapplication.ui.order.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@Composable
fun EmptyOrderHistoryContent(
    onContinueShopping: () -> Unit,
    modifier: Modifier = Modifier,
    styled: Boolean = false,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("You have not placed any orders yet.")
        if (styled) {
            BazaarillaPrimaryButton(onContinueShopping, Modifier.padding(top = BazaarillaDesign.screenInset)) {
                Text("Continue shopping")
            }
        } else Button(
            onClick = onContinueShopping,
            modifier = Modifier.padding(top = 16.dp),
        ) {
            Text("Continue shopping")
        }
    }
}
