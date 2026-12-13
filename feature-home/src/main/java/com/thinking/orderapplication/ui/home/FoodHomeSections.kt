package com.thinking.orderapplication.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.feature.home.R
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@Composable
internal fun FoodDiscoveryBanner(onBrowse: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = BazaarillaDesign.screenInset).clip(BazaarillaDesign.cardShape)
            .heightIn(min = 144.dp).background(Color(0xFF2A170E)),
        contentAlignment = Alignment.CenterStart,
    ) {
        Image(
            painterResource(R.drawable.bazaarilla_food_discovery_banner),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.horizontalGradient(
                    0f to Color(0xDE24150F),
                    0.62f to Color(0x9E24150F),
                    1f to Color.Transparent,
                ),
            ),
        )
        Column(
            Modifier.padding(BazaarillaDesign.screenInset),
            verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingMedium),
        ) {
            Text(
                stringResource(R.string.home_explore_food),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Button(
                onClick = onBrowse,
                modifier = Modifier.heightIn(min = BazaarillaDesign.touchTarget),
                shape = BazaarillaDesign.controlShape,
            ) {
                Text(stringResource(R.string.home_browse_restaurants))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.padding(start = 4.dp))
            }
        }
    }
}

@Composable
internal fun FoodHomeOffers() {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = BazaarillaDesign.screenInset),
        verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
    ) {
        Text(stringResource(R.string.home_offers), style = MaterialTheme.typography.titleLarge)
        Surface(
            shape = BazaarillaDesign.controlShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                Modifier.fillMaxWidth().padding(BazaarillaDesign.spacingMedium),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.home_have_promo), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.home_promo_checkout), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun FoodHomeOrderHistory(onOrders: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = BazaarillaDesign.screenInset),
        verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
    ) {
        Text(stringResource(R.string.home_order_history), style = MaterialTheme.typography.titleLarge)
        Surface(
            onClick = onOrders,
            shape = BazaarillaDesign.controlShape,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = BazaarillaDesign.touchTarget).padding(BazaarillaDesign.spacingMedium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
            ) {
                Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, modifier = Modifier.size(BazaarillaDesign.iconSize))
                Text(stringResource(R.string.home_view_orders), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(BazaarillaDesign.iconSize))
            }
        }
    }
}
