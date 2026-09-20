package com.thinking.orderapplication.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.feature.home.R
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
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("What would you like to order?", style = MaterialTheme.typography.headlineSmall)
            lastSelectedChannel?.let { channel ->
                AssistChip(
                    onClick = { onSelectChannel(channel) },
                    label = { Text("Recently used  ${channel.displayName()}") },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ChannelCard(
                    title = "Food",
                    subtitle = "Meals & restaurants",
                    icon = painterResource(R.drawable.ic_restaurant),
                    onClick = { onSelectChannel(OrderChannel.FOOD) },
                    modifier = Modifier.weight(1f),
                )
                ChannelCard(
                    title = "Market",
                    subtitle = "Grocery & daily needs",
                    icon = painterResource(R.drawable.ic_storefront),
                    onClick = { onSelectChannel(OrderChannel.MARKET) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ChannelCard(
    title: String,
    subtitle: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 152.dp)
            .semantics { role = Role.Button },
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Icon(
                    painter = icon,
                    contentDescription = "$title ordering",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(11.dp).size(22.dp),
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun OrderChannel.displayName(): String = name.lowercase().replaceFirstChar(Char::uppercase)
