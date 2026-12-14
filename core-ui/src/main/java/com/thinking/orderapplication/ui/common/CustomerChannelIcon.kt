package com.thinking.orderapplication.ui.common

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.core.ui.R

@Composable
fun CustomerChannelIcon(
    channel: OrderChannel,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    outlined: Boolean = false,
) {
    when (channel) {
        OrderChannel.FOOD -> Icon(
            painter = painterResource(R.drawable.ic_customer_food),
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint,
        )

        OrderChannel.MARKET -> Icon(
            painter = painterResource(if (outlined) R.drawable.ic_customer_market_outline else R.drawable.ic_customer_market),
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint,
        )

        OrderChannel.UNKNOWN -> Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint,
        )
    }
}

@Composable
fun CustomerChannelLeadingIcon(
    channel: OrderChannel,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    containerSize: Dp = 44.dp,
    iconSize: Dp = 22.dp,
) {
    Surface(
        modifier = modifier.size(containerSize),
        shape = CircleShape,
        color = containerColor,
    ) {
        CustomerChannelIcon(
            channel = channel,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.padding((containerSize - iconSize) / 2).size(iconSize),
        )
    }
}
