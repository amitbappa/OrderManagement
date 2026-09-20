package com.thinking.orderapplication.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.ui.common.CartTopBarAction

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeRoute(
    applicationName: String,
    lastSelectedChannel: OrderChannel?,
    onSelectChannel: (OrderChannel) -> Unit,
    cartItemCount: Int,
    onCart: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(applicationName) },
                actions = { CartTopBarAction(cartItemCount, onCart) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Choose what you would like to order", style = MaterialTheme.typography.titleLarge)
            lastSelectedChannel?.let { Text("Last used: ${it.name.lowercase().replaceFirstChar(Char::uppercase)}") }
            Button(onClick = { onSelectChannel(OrderChannel.FOOD) }, modifier = Modifier.fillMaxWidth()) {
                Text("Food")
            }
            Button(onClick = { onSelectChannel(OrderChannel.MARKET) }, modifier = Modifier.fillMaxWidth()) {
                Text("Market")
            }
        }
    }
}
