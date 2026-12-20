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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import com.thinking.orderapplication.feature.home.R
import com.thinking.orderapplication.ui.common.BazaarillaPrimaryButton
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@Composable
internal fun FoodDiscoveryBanner(onBrowse: () -> Unit) = DiscoveryBanner(
    R.drawable.bazaarilla_food_discovery_banner, R.string.home_explore_food,
    R.string.home_browse_restaurants, Color(0xFF2A170E), Color(0xFF24150F), onBrowse,
)

@Composable
internal fun MarketDiscoveryBanner(onBrowse: () -> Unit) = DiscoveryBanner(
    R.drawable.bazaarilla_market_discovery_banner, R.string.home_explore_market,
    R.string.home_browse_local_stores, Color(0xFF263C14), Color(0xFF263C14), onBrowse,
)

@Composable
private fun DiscoveryBanner(
    @DrawableRes image: Int,
    @StringRes title: Int,
    @StringRes browseLabel: Int,
    backdrop: Color,
    scrimColor: Color,
    onBrowse: () -> Unit,
) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = BazaarillaDesign.screenInset).clip(BazaarillaDesign.cardShape)
            .heightIn(min = 144.dp).background(backdrop),
        contentAlignment = Alignment.CenterStart,
    ) {
        Image(
            painterResource(image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val backgroundGradient = if (rtl) {
            Brush.horizontalGradient(0.25f to Color.Transparent, 0.48f to scrimColor.copy(alpha = 64 / 255f), 1f to scrimColor.copy(alpha = 160 / 255f))
        } else {
            Brush.horizontalGradient(0f to scrimColor.copy(alpha = 160 / 255f), 0.52f to scrimColor.copy(alpha = 64 / 255f), 0.75f to Color.Transparent)
        }
        val scrim = if (rtl || LocalDensity.current.fontScale > 1.15f) scrimColor.copy(alpha = 170 / 255f) else Color.Transparent
        Box(
            Modifier.matchParentSize().background(
                backgroundGradient,
            ).background(scrim),
        )
        Column(
            Modifier.padding(BazaarillaDesign.screenInset),
            verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingMedium),
        ) {
            Text(
                stringResource(title),
                modifier = if (title == R.string.home_explore_market && LocalDensity.current.fontScale <= 1.15f) Modifier.widthIn(max = 160.dp) else Modifier,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            BazaarillaPrimaryButton(onClick = onBrowse) {
                Text(stringResource(browseLabel), modifier = Modifier.weight(1f, fill = false))
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                    modifier = Modifier.padding(start = BazaarillaDesign.spacingSmall).size(BazaarillaDesign.compactIconSize),
                )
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
