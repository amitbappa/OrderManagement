package com.thinking.orderapplication.ui.home

import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import java.text.Bidi
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.feature.home.R
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.common.BazaarillaOutlinedAction
import com.thinking.orderapplication.ui.common.BazaarillaUpdatesAction
import com.thinking.orderapplication.ui.common.CustomerChannelIcon
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.Locale

private const val MARKET_CATEGORIES_KEY = "categories-MARKET"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeRoute(
    deliveryAddress: String,
    onDeliveryAddress: () -> Unit,
    onBrowse: (OrderChannel) -> Unit,
    onSearch: (OrderChannel) -> Unit,
    cartItemCount: Int,
    onCart: (OrderChannel) -> Unit,
    modifier: Modifier = Modifier,
    initialChannel: OrderChannel = OrderChannel.FOOD,
    onBottomBarVisibilityChange: (Boolean) -> Unit = {},
    foodCategoryNames: List<String> = emptyList(),
    selectedFoodCategory: String? = null,
    onFoodCategory: (String?) -> Unit = {},
    onChannelVisible: (OrderChannel) -> Unit = {},
    foodResultsReady: Boolean = true,
    foodResults: LazyListScope.() -> Unit = {},
    remainingFoodResults: LazyListScope.() -> Unit = {},
    foodCategoryContent: (@Composable (onCategorySelected: () -> Unit) -> Unit)? = null,
    foodScrollKey: String? = null,
    onFoodOrderHistory: (() -> Unit)? = null,
    previewChannel: OrderChannel? = null,
    onPreviewChannelChange: ((OrderChannel) -> Unit)? = null,
    homeOwnerId: String? = null,
    onUpdates: (() -> Unit)? = null,
    homeMenu: HomeMenuActions? = null,
    marketResults: LazyListScope.() -> Unit = {},
    marketResultsReady: Boolean = true,
    marketResultKeys: List<String> = emptyList(),
    foodResultKeys: List<String>? = null,
    marketCategories: List<MarketHomeCategory> = marketHomeShortcuts,
) {
    var localSelection by rememberSaveable { mutableStateOf(initialChannel) }
    val selectedChannel = previewChannel ?: localSelection
    val onSelect = onPreviewChannelChange ?: { channel -> localSelection = channel }
    val modeStateHolder = rememberSaveableStateHolder()
    // The signed-in route supplies the session generation. Only MARKET adds new saved state here.
    val marketModeStateHolder = key(homeOwnerId) { rememberSaveableStateHolder() }
    LaunchedEffect(selectedChannel, homeOwnerId) { onChannelVisible(selectedChannel) }

    DisposableEffect(Unit) {
        onDispose { onBottomBarVisibilityChange(true) }
    }

    val content = remember(selectedChannel) { commerceContent(selectedChannel) }
    val modernFood = selectedChannel == OrderChannel.FOOD && onFoodOrderHistory != null
    val modernMarket = selectedChannel == OrderChannel.MARKET && onFoodOrderHistory != null
    val scale = LocalDensity.current.fontScale
    val shortWindow = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() < 500.dp }
    val modernHome = modernFood || modernMarket
    val marketShortcuts = remember(marketCategories) { marketCategories.marketShortcutsByIdentity() }
    val hasMarketCategories = marketShortcuts.isNotEmpty()
    val headerKey = if (modernFood) "food-header" else "market-header"
    val homeHeader: @Composable () -> Unit = {
        key(homeOwnerId) {
            HomeDeliveryContext(
                deliveryAddress, selectedChannel, onDeliveryAddress, onUpdates,
                cartItemCount, { onCart(selectedChannel) },
            ) { HomeMasthead(selectedChannel, onSelect, onDeliveryAddress, homeMenu) }
        }
    }
    BazaarillaTheme(enabled = modernHome) {
        val scrollHeader = modernHome && (scale >= 1.6f || shortWindow)
        Scaffold(modifier = modifier) { scaffoldPadding ->
            val direction = LocalLayoutDirection.current
            // Compose the fixed header and discovery feed in reading order. A separate
            // Scaffold top-bar slot puts the feed before the header in keyboard traversal.
            Column(Modifier.fillMaxSize()) {
                if (modernHome) {
                    if (!scrollHeader) homeHeader()
                } else {
                    CompactDeliveryHeader(
                        address = deliveryAddress,
                        selectedChannel = selectedChannel,
                        onDeliveryAddress = onDeliveryAddress,
                        onSelect = onSelect,
                        cartItemCount = cartItemCount,
                        onCart = { onCart(selectedChannel) },
                        solidSelection = onFoodOrderHistory != null,
                    )
                }
                val feedPadding = PaddingValues(
                    start = scaffoldPadding.calculateStartPadding(direction),
                    end = scaffoldPadding.calculateEndPadding(direction),
                    top = if (scrollHeader) scaffoldPadding.calculateTopPadding() else 0.dp,
                    bottom = scaffoldPadding.calculateBottomPadding(),
                )
                // Each mode owns its list and nested row state, including saved-instance restoration.
                val scrollKey = when {
                    // A new holder alone can reuse the provider's composition when its key matches.
                    modernMarket -> "MARKET:${homeOwnerId.orEmpty()}"
                    selectedChannel == OrderChannel.FOOD && !modernFood -> foodScrollKey ?: selectedChannel.name
                    else -> selectedChannel.name
                }
                val stateHolder = if (modernMarket) marketModeStateHolder else modeStateHolder
                stateHolder.SaveableStateProvider(scrollKey) {
                    val marketCategoryAnchor = if (modernMarket) rememberMarketCategoryAnchor() else null
                    val restoredListState = rememberLazyListState()
                    val loadingListState = rememberLazyListState()
                    // Keep the modern feed mounted while categories and result states change.
                    // Restore by stable section/product key once MARKET discovery is hydrated,
                    // so an inserted or removed product cannot redirect a saved list index.
                    var marketAnchor by rememberSaveable { mutableStateOf<String?>(null) }
                    var marketOffset by rememberSaveable { mutableStateOf(0) }
                    val initialMarketAnchor = remember { marketAnchor }
                    val waitingForMarketProduct = initialMarketAnchor?.startsWith("market-home-product-") == true && !marketResultsReady
                    val marketListState = if (modernMarket) remember(marketResultsReady, scrollHeader, hasMarketCategories) {
                        val keys = buildList {
                            if (scrollHeader) add("market-header")
                            addAll(listOf("search-MARKET", "market-discovery-banner"))
                            if (hasMarketCategories) add(MARKET_CATEGORIES_KEY)
                            addAll(marketResultKeys)
                            addAll(listOf("sponsored-MARKET", "offers-MARKET", "popular-MARKET", "order-again-MARKET"))
                        }
                        val exact = keys.indexOf(marketAnchor)
                        val fallback = when {
                            marketAnchor?.startsWith("market-home-product-") == true ->
                                keys.indexOf("market-discovery-products-status").coerceAtLeast(0)
                            marketAnchor == MARKET_CATEGORIES_KEY ->
                                keys.indexOf(marketResultKeys.firstOrNull() ?: "sponsored-MARKET").coerceAtLeast(0)
                            else -> 0
                        }
                        if (!waitingForMarketProduct) {
                            LazyListState(if (exact >= 0) exact else fallback, if (exact >= 0) marketOffset else 0)
                        } else LazyListState()
                    } else null
                    // Both FOOD kinds may hydrate at different times. Restore the saved item
                    // key only after their previously loaded pages have been recovered.
                    var foodAnchor by rememberSaveable { mutableStateOf<String?>(null) }
                    var foodOffset by rememberSaveable { mutableStateOf(0) }
                    val initialFoodAnchor = remember { foodAnchor }
                    var restoringFood by remember { mutableStateOf(modernFood && foodResultKeys != null && initialFoodAnchor != null) }
                    val foodPrefixKeys = buildList {
                        if (scrollHeader) add(headerKey)
                        addAll(listOf("search-FOOD", "food-discovery-banner", "categories-FOOD"))
                    }
                    val waitingForFood = restoringFood && foodResultKeys != null &&
                        !foodResultsReady && initialFoodAnchor !in foodPrefixKeys
                    LaunchedEffect(restoringFood, waitingForFood, foodResultKeys) {
                        if (restoringFood && !waitingForFood) {
                            val keys = foodPrefixKeys + foodResultKeys.orEmpty() +
                                listOf("food-checkout-promo-note", "food-order-history")
                            val exact = keys.indexOf(initialFoodAnchor)
                            val section = when {
                                initialFoodAnchor?.startsWith("global-dish-") == true ||
                                    initialFoodAnchor?.endsWith("-DISHES") == true -> "global-section-DISHES"
                                initialFoodAnchor?.startsWith("global-store-") == true ||
                                    initialFoodAnchor?.endsWith("-RESTAURANTS") == true -> "global-section-RESTAURANTS"
                                initialFoodAnchor == "food-header" -> "search-FOOD"
                                else -> "categories-FOOD"
                            }
                            val fallback = keys.indexOf(section).takeIf { it >= 0 } ?: 0
                            restoredListState.requestScrollToItem(if (exact >= 0) exact else fallback,
                                if (exact >= 0) foodOffset else 0)
                            restoringFood = false
                        }
                    }
                    val listState = marketListState ?: if (restoringFood ||
                        !modernFood && selectedChannel == OrderChannel.FOOD && !foodResultsReady) {
                        loadingListState
                    } else restoredListState
                    LaunchedEffect(listState, restoringFood, modernFood, foodResultKeys != null, foodResultsReady) {
                        if (modernFood && foodResultKeys != null && !restoringFood) {
                            snapshotFlow {
                                val first = listState.firstVisibleItemIndex
                                val key = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == first }?.key as? String
                                key to listState.firstVisibleItemScrollOffset
                            }.collect { (key, offset) ->
                                // A temporarily shortened loading/error feed must never
                                // replace the saved anchor of a previously hydrated query.
                                if (key != null && (foodResultsReady || foodAnchor == null && key in foodPrefixKeys)) {
                                    foodAnchor = key
                                    foodOffset = offset
                                }
                            }
                        }
                    }
                    LaunchedEffect(marketListState, marketResultsReady) {
                        if (marketListState != null && !waitingForMarketProduct) {
                            snapshotFlow {
                                val first = marketListState.firstVisibleItemIndex
                                val key = marketListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == first }?.key as? String
                                key to marketListState.firstVisibleItemScrollOffset
                            }.collect { (key, offset) ->
                                if (key != null) {
                                    marketAnchor = key
                                    marketOffset = offset
                                }
                            }
                        }
                    }
                    // This tags the scroll anchor's query; selectedFoodCategory remains authoritative.
                    var scrollCategory by rememberSaveable { mutableStateOf(selectedFoodCategory) }
                    LaunchedEffect(selectedFoodCategory) {
                        if (!modernFood && selectedChannel == OrderChannel.FOOD && foodScrollKey == null &&
                            scrollCategory?.trim()?.lowercase(Locale.ROOT) != selectedFoodCategory?.trim()?.lowercase(Locale.ROOT)) {
                            scrollCategory = selectedFoodCategory
                            // Non-suspending: retain the request even while the result list is detached.
                            restoredListState.requestScrollToItem(1)
                            loadingListState.requestScrollToItem(1)
                        }
                    }
                    val resultsScope = rememberCoroutineScope()
                    val resultsPeek = with(LocalDensity.current) { BazaarillaDesign.touchTarget.roundToPx() }
                    val revealResults: () -> Unit = {
                        if (modernFood) {
                            val layout = listState.layoutInfo
                            val categoryRow = layout.visibleItemsInfo.firstOrNull { it.key == "categories-FOOD" }
                            if (categoryRow != null) {
                                val headingTop = categoryRow.offset + categoryRow.size + layout.mainAxisItemSpacing
                                val visibleResults = layout.viewportEndOffset - layout.afterContentPadding - headingTop
                                if (visibleResults < resultsPeek) {
                                    resultsScope.launch { listState.animateScrollBy((resultsPeek - visibleResults).toFloat()) }
                                }
                            }
                        }
                    }
                    LaunchedEffect(listState) {
                        var previousIndex = listState.firstVisibleItemIndex
                        var previousOffset = listState.firstVisibleItemScrollOffset
                        snapshotFlow {
                            Triple(
                                listState.firstVisibleItemIndex,
                                listState.firstVisibleItemScrollOffset,
                                listState.isScrollInProgress,
                            )
                        }
                            .distinctUntilChanged()
                            .collect { (index, offset, isScrollInProgress) ->
                                val nearTop = index == 0 && offset < 32
                                val scrollingDown = index > previousIndex || index == previousIndex && offset > previousOffset
                                when {
                                    modernHome -> onBottomBarVisibilityChange(true)
                                    nearTop -> onBottomBarVisibilityChange(true)
                                    isScrollInProgress -> onBottomBarVisibilityChange(!scrollingDown)
                                }
                                previousIndex = index
                                previousOffset = offset
                            }
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(feedPadding).testTag("home-content"),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(if (modernFood) BazaarillaDesign.screenInset else 20.dp),
                    ) {
                        if (scrollHeader) item(key = headerKey) { homeHeader() }
                        item(key = "search-${selectedChannel.name}") {
                            ScopedSearchBar(
                                channel = selectedChannel,
                                onClick = { onSearch(selectedChannel) },
                                modifier = Modifier.padding(horizontal = BazaarillaDesign.screenInset),
                                modern = modernFood || modernMarket,
                            )
                        }
                        if (modernFood) item(key = "food-discovery-banner") {
                            FoodDiscoveryBanner { onBrowse(OrderChannel.FOOD) }
                        }
                        if (modernMarket) item(key = "market-discovery-banner") {
                            MarketDiscoveryBanner { onBrowse(OrderChannel.MARKET) }
                        }
                        if (!modernMarket || hasMarketCategories) item(
                            key = if (modernMarket) MARKET_CATEGORIES_KEY else "categories-${selectedChannel.name}",
                        ) {
                            if (selectedChannel == OrderChannel.FOOD && foodCategoryContent != null) {
                                foodCategoryContent(revealResults)
                            } else if (selectedChannel == OrderChannel.FOOD) {
                                val categories = remember(content.categories, foodCategoryNames, selectedFoodCategory) {
                                    // Keep the pending query visible while metadata is loading or failed.
                                    // Authoritative removal changes selection to All in the ViewModel.
                                    (content.categories + foodCategoryNames + listOfNotNull(selectedFoodCategory))
                                        .distinctBy { it.trim().lowercase(Locale.ROOT) }
                                }
                                FoodCategoryRow(categories, selectedFoodCategory, illustrated = modernFood) { category ->
                                    if (category != selectedFoodCategory) {
                                        onFoodCategory(category)
                                        revealResults()
                                    }
                                }
                            } else if (marketCategoryAnchor != null) {
                                MarketCategories(marketShortcuts, marketCategoryAnchor, shortWindow) { onBrowse(OrderChannel.MARKET) }
                            } else {
                                CategoryRow(content.categories) { onBrowse(selectedChannel) }
                            }
                        }
                        if (selectedChannel == OrderChannel.FOOD) foodResults()
                        if (modernFood) {
                            remainingFoodResults()
                            item(key = "food-checkout-promo-note") { FoodHomeOffers() }
                            item(key = "food-order-history") { FoodHomeOrderHistory(onFoodOrderHistory) }
                        } else if (modernMarket) {
                            marketResults()
                            marketSections(content) { onBrowse(selectedChannel) }
                        } else {
                            item(key = "sponsored-${selectedChannel.name}") { SponsoredSection(content.sponsored) { onBrowse(selectedChannel) } }
                            item(key = "offers-${selectedChannel.name}") { OfferSection(content.offers) { onBrowse(selectedChannel) } }
                            item(key = "popular-${selectedChannel.name}") { PopularSection(content.popular) { onBrowse(selectedChannel) } }
                            if (selectedChannel == OrderChannel.FOOD) remainingFoodResults()
                            item(key = "order-again-${selectedChannel.name}") {
                                OrderAgainSection(
                                    message = content.orderAgain,
                                    onBrowse = { onBrowse(selectedChannel) },
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodCategoryRow(
    categories: List<String>,
    selectedCategory: String?,
    illustrated: Boolean,
    onCategory: (String?) -> Unit,
) {
    val rowState = rememberLazyListState()
    val selectedKey = selectedCategory?.trim()?.lowercase(Locale.ROOT)
    val selectedIndex = if (selectedKey == null) 0 else categories.indexOfFirst {
        it.trim().lowercase(Locale.ROOT) == selectedKey
    }.takeIf { it >= 0 }?.plus(1) ?: -1
    if (illustrated) {
        RevealSelectedFoodCategory(rowState, selectedKey ?: "all", selectedIndex)
    } else {
        var rowCategory by rememberSaveable { mutableStateOf(selectedKey) }
        LaunchedEffect(selectedKey) {
            if (rowCategory != selectedKey) {
                rowCategory = selectedKey
                if (selectedIndex >= 0) rowState.requestScrollToItem(selectedIndex)
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(if (illustrated) BazaarillaDesign.spacingSmall else 10.dp)) {
        SectionTitle(stringResource(R.string.home_browse_categories), modifier = Modifier.padding(horizontal = BazaarillaDesign.screenInset))
        val artwork = if (illustrated) rememberFoodCategoryArtwork() else null
        LazyRow(
            state = rowState,
            modifier = Modifier.testTag("home-food-categories").selectableGroup().then(
                if (illustrated) Modifier.padding(horizontal = 16.dp)
                    .clip(BazaarillaDesign.cardShape).background(MaterialTheme.colorScheme.primaryContainer)
                else Modifier,
            ),
            contentPadding = if (illustrated) PaddingValues(4.dp) else PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(if (illustrated) 4.dp else 8.dp),
        ) {
            item(key = "all") {
                val label = stringResource(R.string.home_all_categories)
                if (artwork != null) {
                    FoodIllustratedCategory("all", label, selectedCategory == null, { onCategory(null) }, artwork, Modifier.testTag("home-food-all"))
                } else {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onCategory(null) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("home-food-all"),
                    )
                }
            }
            items(categories, key = { "category-$it" }) { category ->
                val key = category.trim().lowercase(Locale.ROOT)
                val selected = key == selectedKey
                val tag = Modifier.testTag("home-food-category-$category")
                if (artwork != null) {
                    FoodIllustratedCategory(key, category, selected, { onCategory(category) }, artwork, tag)
                } else {
                    FilterChip(
                        selected = selected,
                        onClick = { onCategory(category) },
                        label = { Text(category) },
                        modifier = tag.widthIn(max = 280.dp).heightIn(min = 48.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactDeliveryHeader(
    address: String,
    selectedChannel: OrderChannel,
    onDeliveryAddress: () -> Unit,
    onSelect: (OrderChannel) -> Unit,
    cartItemCount: Int,
    onCart: () -> Unit,
    solidSelection: Boolean,
) {
    val food = stringResource(R.string.home_food)
    val market = stringResource(R.string.home_market)
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge
    // Measure translated labels at the current font scale, including Material chip padding.
    // Row spacing plus rounding room at fractional densities.
    val toggleWidth = listOf(food, market).fold(10.dp) { width, label ->
        val textWidth = with(density) { textMeasurer.measure(label, labelStyle).size.width.toDp() }
        width + (textWidth + 32.dp).coerceAtLeast(48.dp)
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val inline = maxWidth >= toggleWidth + 48.dp + 16.dp + 128.dp * density.fontScale.coerceAtLeast(1f)
            if (inline) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeliveryAddress(address, onDeliveryAddress, Modifier.weight(1f))
                    CommerceModeSelector(selectedChannel, onSelect, Modifier.width(toggleWidth), solidSelection)
                    CartTopBarAction(cartItemCount, onCart, Modifier.size(48.dp))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DeliveryAddress(address, onDeliveryAddress, Modifier.weight(1f))
                        CartTopBarAction(cartItemCount, onCart, Modifier.size(48.dp))
                    }
                    CommerceModeSelector(selectedChannel, onSelect, solidSelection = solidSelection)
                }
            }
        }
    }
}

@Composable
private fun HomeDeliveryContext(
    address: String,
    channel: OrderChannel,
    onAddress: () -> Unit,
    onUpdates: (() -> Unit)?,
    cartItemCount: Int,
    onCart: () -> Unit,
    channelSelector: @Composable () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = BazaarillaDesign.screenInset, vertical = BazaarillaDesign.spacingSmall),
            verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
        ) {
            channelSelector()
            BoxWithConstraints {
                val singleLinePreview = maxWidth >= 343.dp && LocalDensity.current.fontScale <= 1.15f
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
                ) {
                    DeliveryAddress(address, onAddress, Modifier.weight(1f), grouped = true,
                        singleLinePreview = singleLinePreview, market = channel == OrderChannel.MARKET)
                    if (onUpdates != null) BazaarillaUpdatesAction(onUpdates)
                    else CartTopBarAction(cartItemCount, onCart, bazaarilla = true, inlineBadge = true)
                }
            }
        }
    }
}

@Composable
private fun DeliveryAddress(
    address: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    grouped: Boolean = false,
    singleLinePreview: Boolean = false,
    market: Boolean = false,
) {
    val description = stringResource(R.string.home_delivery_address)
    val containerColor = when {
        grouped && market -> BazaarillaDesign.marketSupportingSurface
        grouped -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val accent = if (market) BazaarillaDesign.statusSuccess else MaterialTheme.colorScheme.primary
    val addressDirection = remember(address) {
        if (Bidi(address, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT).baseIsLeftToRight()) LayoutDirection.Ltr else LayoutDirection.Rtl
    }
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp)
            .semantics { contentDescription = description },
        shape = BazaarillaDesign.controlShape,
        color = containerColor,
        contentColor = if (grouped) MaterialTheme.colorScheme.onSurface else androidx.compose.material3.contentColorFor(containerColor),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = if (grouped) BazaarillaDesign.spacingMedium else 0.dp, vertical = 4.dp),
        ) {
            Icon(if (grouped) Icons.Outlined.Place else Icons.Filled.LocationOn, contentDescription = null, tint = accent)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.home_deliver_to), style = MaterialTheme.typography.labelMedium,
                    color = if (grouped) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                )
                // Address text may have a different direction from the surrounding app chrome.
                CompositionLocalProvider(LocalLayoutDirection provides addressDirection) {
                    Text(
                        text = address,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = if (singleLinePreview) 1 else if (grouped) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (grouped) Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = accent)
        }
    }
}

@Composable
private fun CommerceModeSelector(
    selected: OrderChannel,
    onSelect: (OrderChannel) -> Unit,
    modifier: Modifier = Modifier,
    solidSelection: Boolean = false,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(OrderChannel.FOOD to R.string.home_food, OrderChannel.MARKET to R.string.home_market).forEach { (channel, labelRes) ->
            val label = stringResource(labelRes)
            val description = stringResource(R.string.home_mode_description, label)
            FilterChip(
                selected = selected == channel,
                onClick = { onSelect(channel) },
                label = { Text(label) },
                colors = if (solidSelection) FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BazaarillaDesign.primaryAction,
                    selectedLabelColor = Color.White,
                ) else FilterChipDefaults.filterChipColors(),
                modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
                    .semantics { contentDescription = description },
            )
        }
    }
}

@Composable
private fun ScopedSearchBar(channel: OrderChannel, onClick: () -> Unit, modifier: Modifier = Modifier, modern: Boolean = false) {
    val placeholder = stringResource(
        if (channel == OrderChannel.FOOD) R.string.home_search_food else R.string.home_search_market,
    )
    if (modern) {
        BazaarillaOutlinedAction(onClick, modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(horizontal = BazaarillaDesign.spacingMedium, vertical = BazaarillaDesign.spacingSmall),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant, style = LocalTextStyle.current)
        }
    }
}

@Composable
private fun CategoryRow(categories: List<String>, onCategory: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Browse categories", modifier = Modifier.padding(horizontal = 16.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(categories, key = { it }) { category ->
                Column(
                    modifier = Modifier.width(76.dp).clip(RoundedCornerShape(16.dp)).clickable { onCategory(category) }
                        .padding(vertical = 6.dp).semantics { role = Role.Button },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier.size(52.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            category.take(1),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Text(category, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SponsoredSection(items: List<PromoItem>, onView: (PromoItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Sponsored", modifier = Modifier.padding(horizontal = 16.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.title }) { item ->
                Card(
                    modifier = Modifier.width(250.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CustomerChannelIcon(item.channel, null, Modifier.size(24.dp), MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                                Text("Sponsored", Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { onView(item) }, contentPadding = PaddingValues(0.dp)) { Text("View") }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfferSection(items: List<PromoItem>, onViewAll: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Offers for you", Modifier.padding(horizontal = 16.dp), "View all", onViewAll)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.title }) { item ->
                Surface(
                    modifier = Modifier.width(190.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun PopularSection(items: List<PromoItem>, onView: (PromoItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Popular", modifier = Modifier.padding(horizontal = 16.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.title }) { item ->
                Card(onClick = { onView(item) }, modifier = Modifier.width(210.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.fillMaxWidth().height(76.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CustomerChannelIcon(item.channel, null, Modifier.size(30.dp), MaterialTheme.colorScheme.primary)
                        }
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderAgainSection(message: String, onBrowse: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Order again", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onBrowse) { Text("Browse") }
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        action?.let { TextButton(onClick = onAction) { Text(it) } }
    }
}

internal data class PromoItem(val title: String, val subtitle: String, val channel: OrderChannel)

internal data class CommerceContent(
    val categories: List<String>,
    val sponsored: List<PromoItem>,
    val offers: List<PromoItem>,
    val popular: List<PromoItem>,
    val orderAgain: String,
)

private fun commerceContent(channel: OrderChannel): CommerceContent = if (channel == OrderChannel.FOOD) {
    CommerceContent(
        categories = listOf("Biryani", "Pizza", "Bengali", "Chinese", "Burger", "Desserts"),
        sponsored = listOf(
            PromoItem("Kitchen Street", "Free delivery on selected meals", channel),
            PromoItem("Biryani House", "Popular combos available today", channel),
        ),
        offers = listOf(
            PromoItem("Meal deals", "Save on selected restaurant orders", channel),
            PromoItem("Quick bites", "Offers on snacks and beverages", channel),
        ),
        popular = listOf(
            PromoItem("Local favourites", "Explore restaurant menus", channel),
            PromoItem("Fast delivery", "Meals prepared for a quicker dispatch", channel),
        ),
        orderAgain = "Your recent restaurant orders will appear here.",
    )
} else {
    CommerceContent(
        categories = marketHomeShortcuts.map(MarketHomeCategory::label),
        sponsored = listOf(
            PromoItem("Daily Basket", "Everyday store essentials", channel),
            PromoItem("Fresh Market", "Fresh produce and household staples", channel),
        ),
        offers = listOf(
            PromoItem("Pantry savings", "Offers on selected household essentials", channel),
            PromoItem("Fresh picks", "Seasonal produce offers", channel),
        ),
        popular = listOf(
            PromoItem("Weekly essentials", "Frequently purchased groceries", channel),
            PromoItem("Neighbourhood stores", "Explore market stores", channel),
        ),
        orderAgain = "Your recent grocery and market orders will appear here.",
    )
}
