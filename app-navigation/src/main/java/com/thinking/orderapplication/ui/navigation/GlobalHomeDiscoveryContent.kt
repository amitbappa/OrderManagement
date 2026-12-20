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
import com.thinking.orderapplication.config.OrderChannel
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
        state.selectedCategory?.let { category ->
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
            if (state.loading || state.refreshing) CircularProgressIndicator(Modifier.testTag("global-loading"))
            if (state.partial && state.error == null) {
                Text(stringResource(R.string.discovery_partial))
                TextButton(onClick = retry, enabled = !state.refreshing && !state.appending) { Text(stringResource(R.string.home_discovery_retry)) }
            }
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("global-error"))
                TextButton(onClick = retry, enabled = !state.loading && !state.refreshing && !state.appending) {
                    Text(stringResource(if (state.errorCode in setOf("DISCOVERY_QUERY_CHANGED", "DISCOVERY_CATEGORY_RETIRED", "DISCOVERY_CATEGORY_NOT_FOUND", "UNSUPPORTED_DISCOVERY_RESULT_KIND")) R.string.discovery_refresh else if (state.errorCode in setOf("INVALID_DISCOVERY_CURSOR", "DISCOVERY_CURSOR_EXPIRED")) R.string.discovery_restart else R.string.home_discovery_retry))
                }
            }
            if (state.ready && state.dishes.isEmpty() && state.restaurants.isEmpty()) Text(stringResource(R.string.discovery_empty))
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
        items(dishes, key = { "global-dish-${it.product.id}" }, contentType = { "discovery-dish" }) { dish ->
            Column(
                Modifier.padding(horizontal = 16.dp).testTag("global-dish-${dish.product.id}"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProductCard(dish.product, imageBaseUrl, onClick = { onProduct(dish.product) }, compact = onBrowse != null, bazaarilla = onBrowse != null, summary = {
                    val modern = onBrowse != null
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
    } else {
        val restaurants = when {
            onBrowse != null -> if (remaining) emptyList() else state.restaurants
            remaining -> state.restaurants.drop(HOME_FIRST_RESTAURANTS)
            else -> state.restaurants.take(HOME_FIRST_RESTAURANTS)
        }
        val compact = if (onBrowse != null) restaurants.take(HOME_FIRST_RESTAURANTS) else emptyList()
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
                    photoLed = onBrowse != null)
            }
        }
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
