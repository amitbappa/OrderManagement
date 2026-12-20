package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.app.navigation.R
import com.thinking.orderapplication.domain.model.UnitType
import com.thinking.orderapplication.domain.model.shortLabel
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.ui.home.FoodIllustratedCategory
import com.thinking.orderapplication.ui.home.RevealSelectedFoodCategory
import com.thinking.orderapplication.ui.home.rememberFoodCategoryArtwork
import com.thinking.orderapplication.ui.product.list.ProductCard
import com.thinking.orderapplication.ui.store.list.StoreCard
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@Composable
internal fun GlobalDiscoveryControls(
    state: GlobalDiscoveryState,
    onCategory: (String) -> Unit,
    onKind: (DiscoveryResultKind) -> Unit,
    illustrated: Boolean = false,
    onCategorySelected: () -> Unit = {},
) {
    val row = rememberLazyListState()
    val categories = state.metadata?.categories.orEmpty()
    val selectedIndex = categories.indexOfFirst { it.key == state.categoryKey }
    if (illustrated) {
        RevealSelectedFoodCategory(row, state.categoryKey, selectedIndex)
    } else {
        LaunchedEffect(state.categoryKey, state.metadata) {
            if (selectedIndex >= 0) row.requestScrollToItem(selectedIndex)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val artwork = if (illustrated) rememberFoodCategoryArtwork() else null
        if (illustrated) {
            Text(
                stringResource(R.string.home_browse_food_categories),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        LazyRow(
            state = row,
            contentPadding = if (illustrated) PaddingValues(4.dp) else PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(if (illustrated) 4.dp else 8.dp),
            modifier = Modifier.testTag("home-global-categories").selectableGroup().then(
                if (illustrated) Modifier.padding(horizontal = 16.dp)
                    .clip(BazaarillaDesign.cardShape).background(MaterialTheme.colorScheme.primaryContainer)
                else Modifier,
            ),
        ) {
            items(categories, key = { it.key }) { category ->
                val selected = state.categoryKey == category.key
                val tag = Modifier.testTag("global-category-${category.key}")
                if (artwork != null) {
                    FoodIllustratedCategory(category.key, category.label, selected, {
                        if (!selected) {
                            onCategory(category.key)
                            onCategorySelected()
                        }
                    }, artwork, tag)
                } else {
                    FilterChip(selected = selected, onClick = { onCategory(category.key) },
                        label = { Text(category.label) }, modifier = tag.widthIn(max = 280.dp).heightIn(min = 48.dp))
                }
            }
        }
        state.selectedCategory?.takeUnless { illustrated }?.let { category ->
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("home-result-kinds")) {
                category.supportedResultKinds.forEachIndexed { index, kind ->
                    SegmentedButton(selected = state.kind == kind, onClick = { onKind(kind) },
                        shape = SegmentedButtonDefaults.itemShape(index, category.supportedResultKinds.size),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("global-kind-${kind.name}")) {
                        Text(stringResource(if (kind == DiscoveryResultKind.DISHES) R.string.discovery_dishes else R.string.home_restaurants))
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.globalDiscoveryResults(
    state: GlobalDiscoveryState, imageBaseUrl: String, retry: () -> Unit, loadMore: () -> Unit,
    onProduct: (Product) -> Unit, onStore: (Store) -> Unit, remaining: Boolean = false,
    onBrowse: (() -> Unit)? = null,
) {
    if (!remaining) item(key = "global-status", contentType = "discovery-status") {
        val awaitingResults = !state.ready || state.dishes.isEmpty() && state.restaurants.isEmpty()
        // Keep the category and its feedback area anchored while the selected
        // query loses its previously loaded rows. Lower sections remain scrollable.
        val feedbackArea = if (onBrowse != null && awaitingResults) Modifier.fillParentMaxHeight(.55f) else Modifier
        Column(feedbackArea.fillMaxWidth().padding(horizontal = 16.dp).testTag("global-discovery-status"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.kind == DiscoveryResultKind.DISHES) {
                HomeDiscoveryHeading(if (onBrowse != null) R.string.home_explore_dishes else R.string.discovery_dishes)
            } else HomeDiscoveryHeading(if (onBrowse != null) R.string.home_explore_restaurants else R.string.home_restaurants, onBrowse)
            state.selectedCategory?.let { Text(it.label) }
            state.removedCategory?.let { Text(stringResource(R.string.discovery_category_removed, it), Modifier.testTag("global-category-removed")) }
            DiscoveryFeedback(state.section(state.kind).copy(loading = state.loading, refreshing = state.refreshing,
                error = state.error, errorCode = state.errorCode), retry)
        }
    }
    if (!state.ready) return
    if (state.kind == DiscoveryResultKind.DISHES) {
        // Preserve the selected kind and loaded result order. The modern Home places
        // all actual dish rows and their pagination ahead of the factual Offers note.
        val dishes = when {
            onBrowse != null -> if (remaining) emptyList() else state.dishes
            remaining -> state.dishes.drop(HOME_FIRST_RESTAURANTS)
            else -> state.dishes.take(HOME_FIRST_RESTAURANTS)
        }
        discoveryDishRows(dishes, imageBaseUrl, onBrowse != null, onProduct)
    } else {
        val restaurants = when {
            onBrowse != null -> if (remaining) emptyList() else state.restaurants
            remaining -> state.restaurants.drop(HOME_FIRST_RESTAURANTS)
            else -> state.restaurants.take(HOME_FIRST_RESTAURANTS)
        }
        discoveryRestaurantRows(restaurants, imageBaseUrl, onBrowse != null, onBrowse != null, onStore)
    }
    if (remaining && (state.hasNext || state.appending)) item(key = "global-pagination", contentType = "discovery-pagination") {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            if (state.appending) CircularProgressIndicator(Modifier.testTag("global-append-loading"))
            else TextButton(onClick = if (state.error != null) retry else loadMore,
                enabled = !state.refreshing, modifier = Modifier.testTag("global-load-more")) {
                Text(stringResource(if (state.error == null) R.string.discovery_load_more else R.string.home_discovery_retry))
            }
        }
    }
}

private fun LazyListScope.discoveryDishRows(
    dishes: List<DiscoveryDish>, imageBaseUrl: String, modern: Boolean, onProduct: (Product) -> Unit,
) {
    items(dishes, key = { "global-dish-${it.product.id}" }, contentType = { "discovery-dish" }) { dish ->
        Column(
            Modifier.padding(horizontal = 16.dp).testTag("global-dish-${dish.product.id}"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ProductCard(dish.product, imageBaseUrl, onClick = { onProduct(dish.product) }, compact = modern, bazaarilla = modern, summary = {
                val price = stringResource(if (dish.priceKind == "REFERENCE") R.string.discovery_reference_price else R.string.discovery_price,
                    dish.currency, dish.amount.toPlainString())
                val status = stringResource(when {
                    dish.storeStatus == "UNKNOWN" -> R.string.discovery_availability_unknown
                    !dish.product.available || !dish.hasOrderableVariant -> R.string.discovery_item_unavailable
                    dish.browseOnly -> R.string.discovery_ordering_unavailable
                    else -> R.string.discovery_item_available
                })
                val preview = dish.product.variants.singleOrNull()
                Text(dish.product.storeName.orEmpty(), style = if (modern) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium)
                if (modern) {
                    preview?.let {
                        val quantity = if (it.quantityValue.signum() > 0 && it.unitType != UnitType.UNKNOWN) {
                            "${it.quantityValue.stripTrailingZeros().toPlainString()} ${it.unitType.shortLabel}"
                        } else null
                        Text(listOfNotNull(it.displayLabel, quantity).distinct().joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium)
                    }
                    HomeOfferActionRow(price)
                    Text(status, style = MaterialTheme.typography.labelMedium)
                } else {
                    Text(price, style = MaterialTheme.typography.titleMedium)
                    Text(status)
                }
                if (dish.storeStatus == "UNAVAILABLE") Text(dish.merchantMessage,
                    style = if (modern) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyLarge)
                preview?.let {
                    Text(if (modern) stringResource(R.string.home_discovery_variant_stock, it.stock, dish.activeVariantCount)
                        else stringResource(R.string.discovery_variant_preview, it.displayLabel, it.stock, dish.activeVariantCount),
                        style = MaterialTheme.typography.labelMedium)
                }
                if (!modern) Text(stringResource(R.string.discovery_view_details), style = MaterialTheme.typography.labelMedium)
            })
        }
    }
}

private fun LazyListScope.discoveryRestaurantRows(
    restaurants: List<DiscoveryRestaurant>, imageBaseUrl: String, modern: Boolean, compactShelf: Boolean, onStore: (Store) -> Unit,
) {
    val compact = if (compactShelf) restaurants.take(HOME_FIRST_RESTAURANTS) else emptyList()
    if (compact.isNotEmpty()) item(key = "global-store-${compact.first().store.id}", contentType = "restaurant-shelf") {
        Box(Modifier.padding(horizontal = 16.dp)) {
            HomeMerchantShelf(compact.map { it.store }, imageBaseUrl, { "global-store-${it.id}" }, onStore,
                availabilityLabel = { store ->
                    if (compact.first { it.store.id == store.id }.availabilityStatus == "UNKNOWN") {
                        stringResource(R.string.discovery_availability_unknown)
                    } else null
                })
        }
    }
    items(restaurants.drop(compact.size), key = { "global-store-${it.store.id}" }, contentType = { "discovery-store" }) { restaurant ->
        Box(Modifier.padding(horizontal = 16.dp).testTag("global-store-${restaurant.store.id}")) {
            StoreCard(restaurant.store, imageBaseUrl, onClick = { onStore(restaurant.store) },
                availabilityLabel = if (restaurant.availabilityStatus == "UNKNOWN") stringResource(R.string.discovery_availability_unknown) else null,
                photoLed = modern)
        }
    }
}

@Composable
private fun DiscoveryFeedback(
    section: GlobalDiscoverySection,
    retry: () -> Unit,
    suffix: String = "",
    retryLabel: Int = R.string.home_discovery_retry,
    showEmpty: Boolean = true,
) {
    if (section.loading || section.refreshing) CircularProgressIndicator(Modifier.testTag("global-loading$suffix"))
    if (section.partial && section.error == null) {
        Text(stringResource(R.string.discovery_partial))
        TextButton(onClick = retry, enabled = !section.refreshing && !section.appending) {
            Text(stringResource(retryLabel))
        }
    }
    section.error?.let {
        Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("global-error$suffix"))
        TextButton(onClick = retry, enabled = !section.loading && !section.refreshing && !section.appending,
            modifier = Modifier.testTag("global-retry$suffix")) {
            Text(stringResource(when (section.errorCode) {
                "DISCOVERY_QUERY_CHANGED", "DISCOVERY_CATEGORY_RETIRED", "DISCOVERY_CATEGORY_NOT_FOUND",
                "UNSUPPORTED_DISCOVERY_RESULT_KIND" -> R.string.discovery_refresh
                "INVALID_DISCOVERY_CURSOR", "DISCOVERY_CURSOR_EXPIRED" -> R.string.discovery_restart
                else -> retryLabel
            }))
        }
    }
    if (showEmpty && section.ready && section.dishes.isEmpty() && section.restaurants.isEmpty()) {
        Text(stringResource(R.string.discovery_empty))
    }
}

private fun DiscoveryResultKind.headingKey() = "global-section-${name}"
private fun DiscoveryResultKind.tailKey() = "global-more-${name}"
private fun DiscoveryResultKind.paginationKey() = "global-pagination-${name}"
private fun DiscoveryResultKind.retryLabel() =
    if (this == DiscoveryResultKind.RESTAURANTS) R.string.home_retry_restaurants else R.string.home_retry_dishes
private fun GlobalDiscoverySection.hasTail(kind: DiscoveryResultKind) =
    if (kind == DiscoveryResultKind.RESTAURANTS) restaurants.size > HOME_FIRST_RESTAURANTS
    else dishes.size > HOME_FIRST_RESTAURANTS

private val GlobalDiscoveryState.showMetadataStatus: Boolean
    get() = metadata == null || metadataLoading || metadataError != null

/** The list's saved anchor uses the same stable keys as the actual combined feed. */
internal fun GlobalDiscoveryState.combinedItemKeys(): List<String> = buildList {
    if (showMetadataStatus) add("global-metadata-status")
    if (metadata != null) {
        for (kind in visibleKinds) {
            val section = section(kind)
            add(kind.headingKey())
            if (!section.ready) continue
            if (kind == DiscoveryResultKind.RESTAURANTS) {
                section.restaurants.firstOrNull()?.let { add("global-store-${it.store.id}") }
            } else addAll(section.dishes.take(HOME_FIRST_RESTAURANTS).map { "global-dish-${it.product.id}" })
        }
        for (kind in visibleKinds) {
            val section = section(kind)
            if (!section.ready) continue
            if (section.hasTail(kind)) {
                add(kind.tailKey())
                if (kind == DiscoveryResultKind.RESTAURANTS) {
                    addAll(section.restaurants.drop(HOME_FIRST_RESTAURANTS).map { "global-store-${it.store.id}" })
                } else addAll(section.dishes.drop(HOME_FIRST_RESTAURANTS).map { "global-dish-${it.product.id}" })
            }
            if (section.hasNext || section.appending) add(kind.paginationKey())
        }
    }
}

/** Both supported shelves appear before any remaining loaded rows and explicit pagination. */
internal fun LazyListScope.combinedGlobalDiscoveryResults(
    state: GlobalDiscoveryState,
    imageBaseUrl: String,
    retryMetadata: () -> Unit,
    retry: (DiscoveryResultKind) -> Unit,
    loadMore: (DiscoveryResultKind) -> Unit,
    onProduct: (Product) -> Unit,
    onStore: (Store) -> Unit,
    onBrowse: () -> Unit,
) {
    if (state.showMetadataStatus) item("global-metadata-status", contentType = "discovery-status") {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.metadata == null) HomeDiscoveryHeading(R.string.home_explore_restaurants, onBrowse)
            DiscoveryFeedback(GlobalDiscoverySection(loading = state.metadataLoading,
                error = state.metadataError, errorCode = state.metadataErrorCode), retryMetadata,
                suffix = "-metadata", showEmpty = false)
        }
    }
    if (state.metadata == null) return
    for (kind in state.visibleKinds) {
        val section = state.section(kind)
        val restaurant = kind == DiscoveryResultKind.RESTAURANTS
        item(kind.headingKey(), contentType = "discovery-status") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag(kind.headingKey()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (restaurant) HomeDiscoveryHeading(R.string.home_explore_restaurants, onBrowse)
                else HomeDiscoveryHeading(R.string.home_explore_dishes)
                if (kind == state.visibleKinds.first()) {
                    state.selectedCategory?.let { Text(it.label) }
                    state.removedCategory?.let {
                        Text(stringResource(R.string.discovery_category_removed, it), Modifier.testTag("global-category-removed"))
                    }
                }
                DiscoveryFeedback(section, { retry(kind) }, "-${kind.name}", kind.retryLabel())
            }
        }
        if (!section.ready) continue
        if (restaurant) discoveryRestaurantRows(section.restaurants.take(HOME_FIRST_RESTAURANTS),
            imageBaseUrl, modern = true, compactShelf = true, onStore = onStore)
        else discoveryDishRows(section.dishes.take(HOME_FIRST_RESTAURANTS), imageBaseUrl, modern = true, onProduct = onProduct)
    }
    for (kind in state.visibleKinds) {
        val section = state.section(kind)
        if (!section.ready) continue
        val restaurant = kind == DiscoveryResultKind.RESTAURANTS
        if (section.hasTail(kind)) {
            item(kind.tailKey(), contentType = "discovery-status") {
                Text(stringResource(if (restaurant) R.string.home_more_restaurants else R.string.home_more_dishes),
                    Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleLarge)
            }
            if (restaurant) discoveryRestaurantRows(section.restaurants.drop(HOME_FIRST_RESTAURANTS),
                imageBaseUrl, modern = true, compactShelf = false, onStore = onStore)
            else discoveryDishRows(section.dishes.drop(HOME_FIRST_RESTAURANTS), imageBaseUrl, modern = true, onProduct = onProduct)
        }
        if (section.hasNext || section.appending) item(kind.paginationKey(), contentType = "discovery-pagination") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                if (section.appending) CircularProgressIndicator(Modifier.testTag("global-append-loading-${kind.name}"))
                else TextButton(onClick = { if (section.error != null) retry(kind) else loadMore(kind) },
                    enabled = !section.refreshing, modifier = Modifier.testTag("global-load-more-${kind.name}")) {
                    Text(stringResource(if (section.error != null) kind.retryLabel()
                    else if (restaurant) R.string.home_load_more_restaurants else R.string.home_load_more_dishes))
                }
            }
        }
    }
}
