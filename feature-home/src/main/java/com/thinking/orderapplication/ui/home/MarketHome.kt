package com.thinking.orderapplication.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.feature.home.R
import com.thinking.orderapplication.ui.common.*
import com.thinking.orderapplication.ui.theme.BazaarillaDesign as Design

@Composable
internal fun MarketHeader(
    address: String,
    onAddress: () -> Unit,
    onSelect: (OrderChannel) -> Unit,
    count: Int,
    onCart: () -> Unit,
) {
    val description = stringResource(R.string.home_delivery_address)
    Column(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Design.screenInset, vertical = Design.spacingSmall),
        verticalArrangement = Arrangement.spacedBy(Design.spacingSmall),
    ) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Design.spacingSmall),
        ) {
            Text(stringResource(R.string.home_brand_name), Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.titleLarge)
            HomeChannelSwitch(OrderChannel.MARKET, onSelect)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Design.spacingSmall)) {
            Surface(
                onClick = onAddress,
                color = Design.marketSupportingSurface,
                shape = Design.controlShape,
                modifier = Modifier.weight(1f).heightIn(min = Design.touchTarget).semantics { contentDescription = description },
            ) {
                Row(Modifier.padding(Design.spacingSmall), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Place, null, tint = Design.statusSuccess)
                    Column(Modifier.padding(start = Design.spacingSmall)) {
                        Text(stringResource(R.string.home_deliver_to), style = MaterialTheme.typography.labelMedium)
                        Text(address, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            CartTopBarAction(count, onCart, bazaarilla = true, inlineBadge = true)
        }
    }
}

@Composable
internal fun MarketCategories(categories: List<String>, browse: () -> Unit) {
    val artwork = ImageBitmap.imageResource(R.drawable.bazaarilla_market_categories)
    Column(Modifier.padding(horizontal = Design.screenInset)) {
        MarketTitle(stringResource(R.string.home_browse_categories))
        Surface(color = Design.marketSupportingSurface, shape = Design.cardShape) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(Design.spacingSmall)) {
                val gap = Design.spacingSmall
                val minWidth = 96.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
                val columns = ((maxWidth + gap) / (minWidth + gap)).toInt().coerceIn(1, 3)
                val tileWidth = (maxWidth - gap * (columns - 1)) / columns
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    categories.chunked(columns).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                            row.forEach { label ->
                                val index = categories.indexOf(label)
                                BazaarillaOutlinedAction(browse, Modifier.weight(1f)) {
                                    Column(Modifier.padding(Design.spacingExtraSmall), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Canvas(Modifier.size(minOf(76.dp, tileWidth - 12.dp))
                                            .clip(Design.controlShape).testTag("market-category-art-$index")) {
                                            val cell = IntSize(artwork.width / 3, artwork.height / 2)
                                            drawImage(
                                                artwork,
                                                srcOffset = IntOffset(cell.width * (index % 3), cell.height * (index / 3)),
                                                srcSize = cell,
                                                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                                                filterQuality = FilterQuality.Medium,
                                            )
                                        }
                                        Text(label, Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketTitle(title: String, action: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = Design.spacingSmall), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (action != null) TextButton(action) { Text("View all") }
    }
}

@Composable
private fun MarketPair(items: List<PromoItem>, card: @Composable (PromoItem, Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 300.dp * LocalDensity.current.fontScale) {
            Column(verticalArrangement = Arrangement.spacedBy(Design.spacingSmall)) {
                items.forEach { card(it, Modifier.fillMaxWidth()) }
            }
        } else {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Design.spacingSmall)) {
                items.forEach { card(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun PromoCopy(item: PromoItem, sponsored: Boolean = false, view: (() -> Unit)? = null) {
    Column(Modifier.padding(Design.spacingMedium), verticalArrangement = Arrangement.spacedBy(Design.spacingSmall)) {
        if (sponsored) CustomerChannelIcon(item.channel, null, tint = Design.statusSuccess)
        if (sponsored) Text("Sponsored", style = MaterialTheme.typography.labelMedium)
        Text(item.title, style = MaterialTheme.typography.titleMedium)
        Text(item.subtitle, style = MaterialTheme.typography.bodyMedium)
        if (view != null) TextButton(view) { Text("View") }
    }
}

internal fun LazyListScope.marketSections(content: CommerceContent, browse: () -> Unit) {
    val inset = Modifier.padding(horizontal = Design.screenInset)
    item("sponsored-MARKET") {
        Column(inset) {
            MarketTitle("Sponsored")
            MarketPair(content.sponsored) { item, modifier ->
                BazaarillaPanel(modifier) { PromoCopy(item, sponsored = true, view = browse) }
            }
        }
    }
    item("offers-MARKET") {
        Column(inset) {
            MarketTitle("Offers for you", browse)
            MarketPair(content.offers) { item, modifier ->
                BazaarillaPanel(modifier, Design.marketSupportingSurface) { PromoCopy(item) }
            }
        }
    }
    item("popular-MARKET") {
        Column(inset) {
            MarketTitle("Popular")
            MarketPair(content.popular) { item, modifier ->
                BazaarillaPanel(browse, modifier) {
                    Column(Modifier.padding(top = Design.spacingMedium, start = Design.spacingMedium)) {
                        CustomerChannelIcon(item.channel, null)
                        PromoCopy(item)
                    }
                }
            }
        }
    }
    item("order-again-MARKET") {
        BazaarillaPanel(inset.fillMaxWidth()) {
            Column(Modifier.padding(Design.spacingMedium), verticalArrangement = Arrangement.spacedBy(Design.spacingSmall)) {
                MarketTitle("Order again")
                Text(content.orderAgain, style = MaterialTheme.typography.bodyMedium)
                BazaarillaPrimaryButton(browse) { Text("Browse") }
            }
        }
    }
}
