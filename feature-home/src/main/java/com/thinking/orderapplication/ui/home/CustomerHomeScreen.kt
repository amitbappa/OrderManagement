package com.thinking.orderapplication.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.config.OrderChannel

@Composable
fun CustomerHomeRoute(
    applicationName: String,
    lastSelectedChannel: OrderChannel?,
    onSelectChannel: (OrderChannel) -> Unit,
    onProfile: () -> Unit,
    onOrders: () -> Unit,
    onWishlist: () -> Unit,
    notificationsContent: @Composable () -> Unit = {},
    onLogout: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(applicationName, style = MaterialTheme.typography.headlineMedium)
        Text("Choose what you would like to order")
        lastSelectedChannel?.let { Text("Last used: ${it.name.lowercase().replaceFirstChar(Char::uppercase)}") }
        Button(onClick = { onSelectChannel(OrderChannel.FOOD) }, modifier = Modifier.fillMaxWidth()) {
            Text("Food")
        }
        Button(onClick = { onSelectChannel(OrderChannel.MARKET) }, modifier = Modifier.fillMaxWidth()) {
            Text("Market")
        }
        Button(onClick = onOrders, modifier = Modifier.fillMaxWidth()) { Text("Orders") }
        Button(onClick = onWishlist, modifier = Modifier.fillMaxWidth()) { Text("Wishlist") }
        notificationsContent()
        Button(onClick = onProfile, modifier = Modifier.fillMaxWidth()) { Text("Profile") }
        Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Log out") }
    }
}
