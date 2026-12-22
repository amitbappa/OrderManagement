package com.thinking.orderapplication.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.feature.home.R
import com.thinking.orderapplication.ui.common.*
import com.thinking.orderapplication.ui.theme.BazaarillaDesign as Design

private val MarketCategoryAnchorSaver = listSaver<MarketCategoryAnchor?, Any>(
    save = { anchor -> anchor?.let { listOf(it.id, it.offset, it.geometry) }.orEmpty() },
    restore = { MarketCategoryAnchor(it[0] as String, it[1] as Int, it[2] as String) },
)

@Composable
internal fun rememberMarketCategoryAnchor(): MutableState<MarketCategoryAnchor?> =
    rememberSaveable(stateSaver = MarketCategoryAnchorSaver) { mutableStateOf(null) }

@Composable
internal fun MarketCategories(
    categories: List<MarketHomeCategory>,
    anchor: MutableState<MarketCategoryAnchor?>,
    shortWindow: Boolean,
    browse: () -> Unit,
) {
    Column(Modifier.padding(horizontal = Design.screenInset)) {
        MarketTitle(stringResource(R.string.home_browse_categories))
        Surface(color = Design.marketSupportingSurface, shape = Design.cardShape) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(Design.spacingSmall)) {
                val gap = Design.spacingSmall
                val density = LocalDensity.current
                val direction = LocalLayoutDirection.current
                val fontScale = density.fontScale.coerceAtLeast(1f)
                val gapPx = with(density) { gap.roundToPx() }
                // Allocate integral pixels so three tiles at the initial position fit without a false overflow.
                val threeColumnWidth = with(density) { ((maxWidth.roundToPx() - gapPx * 2) / 3).toDp() }
                val fitsThreeColumns = threeColumnWidth >= 96.dp * fontScale
                val textMeasurer = rememberTextMeasurer()
                val style = MaterialTheme.typography.labelMedium
                val threeColumnTextWidth = with(density) {
                    (threeColumnWidth - Design.spacingSmall).roundToPx().coerceAtLeast(0)
                }
                val twoRows = remember(categories, shortWindow, fitsThreeColumns, fontScale,
                    threeColumnTextWidth, textMeasurer, style) {
                    categories.size > 3 && !shortWindow && fontScale < 2f && fitsThreeColumns &&
                        categories.none { category ->
                            textMeasurer.measure(category.label, style, maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                constraints = Constraints(maxWidth = threeColumnTextWidth)).hasVisualOverflow
                        }
                }
                val columns = if (twoRows) 3 else 1
                val tileWidth = when {
                    twoRows || (categories.size <= 3 && fitsThreeColumns) -> threeColumnWidth
                    else -> (128.dp * fontScale).coerceIn(Design.touchTarget, maxWidth.coerceAtLeast(Design.touchTarget))
                }
                val tileTextWidth = with(density) { (tileWidth - Design.spacingSmall).roundToPx().coerceAtLeast(0) }
                val lineLimit = if (twoRows) 2 else 4
                val labelLines = remember(categories, textMeasurer, style, tileTextWidth, lineLimit) {
                    categories.maxOf { category ->
                        textMeasurer.measure(category.label, style, maxLines = lineLimit,
                            overflow = TextOverflow.Ellipsis, constraints = Constraints(maxWidth = tileTextWidth)).lineCount
                    }
                }
                val groupSize = if (twoRows) 6 else 1
                val groups = remember(categories, groupSize) { categories.chunked(groupSize) }
                val stride = with(density) { tileWidth.roundToPx() + gapPx }
                val geometry = "$columns/$stride/$gapPx/$fontScale/$direction"
                val state = remember(groups, geometry) {
                    val position = marketCategoryPosition(groups, anchor.value, columns, stride, geometry)
                    LazyListState(position.group, position.offset)
                }
                LaunchedEffect(state) {
                    snapshotFlow {
                        val index = state.firstVisibleItemIndex
                        val group = groups.getOrNull(index)
                        if (state.layoutInfo.visibleItemsInfo.isEmpty() || group == null) {
                            null
                        } else {
                            val offset = state.firstVisibleItemScrollOffset
                            val column = (offset / stride).coerceAtMost(minOf(columns, group.size) - 1)
                            MarketCategoryAnchor(group[column].id, offset - column * stride, geometry)
                        }
                    }.collect { current ->
                        if (current != null) anchor.value = current
                    }
                }
                val artwork = ImageBitmap.imageResource(R.drawable.bazaarilla_market_categories)
                val canScroll by remember(state) {
                    derivedStateOf { state.canScrollBackward || state.canScrollForward }
                }
                Column {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().testTag("market-category-shelf").focusGroup(),
                        state = state,
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        items(groups, key = { it.first().id }) { group ->
                            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                                group.chunked(columns).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                        row.forEach { category ->
                                            key(category.id) {
                                                MarketCategoryTile(category, artwork, tileWidth, labelLines, browse)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (canScroll) {
                        val tileColumns = groups.sumOf { minOf(columns, it.size) }
                        MarketCategoryScrollIndicator(state, columns, stride, tileColumns * stride - gapPx)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketCategoryTile(
    category: MarketHomeCategory,
    artwork: ImageBitmap,
    tileWidth: Dp,
    labelLines: Int,
    browse: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val focusColor = MaterialTheme.colorScheme.primary
    val tileModifier = Modifier.width(tileWidth).testTag("market-category-${category.id}")
        .semantics { role = Role.Button }
        .onFocusChanged { focused = it.isFocused }
        .then(if (focused) Modifier.border(2.dp, focusColor, Design.controlShape) else Modifier)
    val artSource = remember(category.id, artwork) {
        marketCategoryArtSource(category.id, artwork.width, artwork.height)
    }
    BazaarillaOutlinedAction(browse, tileModifier) {
        Column(Modifier.padding(Design.spacingExtraSmall), horizontalAlignment = Alignment.CenterHorizontally) {
            val artSize = Modifier.size(minOf(76.dp, tileWidth - Design.spacingMedium)).clip(Design.controlShape)
            if (artSource == null) {
                Box(artSize.background(Design.marketSupportingSurface).testTag("market-category-fallback-${category.id}"),
                    contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.market_category_fallback), contentDescription = null,
                        tint = Design.statusSuccess, modifier = Modifier.size(36.dp))
                }
            } else {
                Canvas(artSize.testTag("market-category-art-${category.id}")) {
                    val destination = IntSize(size.width.roundToInt(), size.height.roundToInt())
                    if (destination.width > 0 && destination.height > 0) {
                        drawImage(
                            artwork,
                            srcOffset = IntOffset(artSource.x, artSource.y),
                            srcSize = IntSize(artSource.width, artSource.height),
                            dstSize = destination,
                            filterQuality = FilterQuality.Medium,
                        )
                    }
                }
            }
            Text(category.label, Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center, minLines = labelLines, maxLines = labelLines, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MarketCategoryScrollIndicator(state: LazyListState, columns: Int, stride: Int, contentWidth: Int) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().padding(top = Design.spacingExtraSmall).height(3.dp)
        .testTag("market-category-scroll-indicator")) {
        val overflow = contentWidth - size.width
        if (overflow <= 0f) return@Canvas
        val thumbWidth = (size.width * size.width / contentWidth).coerceIn(minOf(24.dp.toPx(), size.width), size.width)
        val leadingOffset = state.firstVisibleItemIndex * columns * stride + state.firstVisibleItemScrollOffset
        val progress = (leadingOffset / overflow).coerceIn(0f, 1f)
        val left = (size.width - thumbWidth) * if (layoutDirection == LayoutDirection.Rtl) 1f - progress else progress
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(trackColor, cornerRadius = radius)
        drawRoundRect(Design.statusSuccess, topLeft = Offset(left, 0f), size = Size(thumbWidth, size.height), cornerRadius = radius)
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
