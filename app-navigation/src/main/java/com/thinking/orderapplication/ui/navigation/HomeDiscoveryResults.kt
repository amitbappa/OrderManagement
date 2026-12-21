package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.app.navigation.R
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.ui.store.list.StoreCard

// Split around the existing promotions so sponsored content remains reachable in a large catalog.
internal const val HOME_FIRST_RESTAURANTS = 3

internal fun LazyListScope.homeDiscoveryResults(
    state: HomeDiscoveryState,
    imageBaseUrl: String,
    onRetry: () -> Unit,
    onStore: (Store) -> Unit,
    remaining: Boolean = false,
    onBrowse: (() -> Unit)? = null,
) {
    if (!remaining) item(key = "food-discovery-status", contentType = "discovery-status") {
        val feedbackArea = if (onBrowse != null && (!state.resultsReady || state.restaurants.isEmpty())) {
            Modifier.fillParentMaxHeight(.55f)
        } else Modifier
        Column(
            feedbackArea.fillMaxWidth().padding(horizontal = 16.dp).testTag("home-discovery-status"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HomeDiscoveryHeading(if (onBrowse != null) R.string.home_explore_restaurants else R.string.home_restaurants, onBrowse)
            state.selectedCategory?.let {
                Text(stringResource(R.string.home_menu_section_results, it), style = MaterialTheme.typography.bodyMedium)
            }
            state.removedCategory?.let {
                Text(stringResource(R.string.home_category_removed, it), Modifier.testTag("home-category-removed"))
            }
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.testTag("home-discovery-loading"))
                state.errorMessage != null -> {
                    Text(state.errorMessage, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.home_discovery_retry)) }
                }
                state.unsupportedCategory -> Text(stringResource(R.string.home_menu_section_unsupported))
                state.resultsReady && state.restaurants.isEmpty() -> Text(stringResource(R.string.home_restaurants_empty))
            }
            state.warningMessage?.let {
                Text(stringResource(R.string.home_discovery_partial_error), color = MaterialTheme.colorScheme.error)
                Text(it, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetry, enabled = !state.isRefreshing) { Text(stringResource(R.string.home_discovery_retry)) }
            }
            if (state.isRefreshing) {
                CircularProgressIndicator(Modifier.testTag("home-discovery-refreshing"))
            }
        }
    }
    if (!state.resultsReady) return
    val restaurants = when {
        onBrowse != null -> if (remaining) emptyList() else state.restaurants
        remaining -> state.restaurants.drop(HOME_FIRST_RESTAURANTS)
        else -> state.restaurants.take(HOME_FIRST_RESTAURANTS)
    }
    val compact = if (onBrowse != null) restaurants.take(HOME_FIRST_RESTAURANTS) else emptyList()
    if (compact.isNotEmpty()) item(key = "food-restaurant-${compact.first().id}", contentType = "restaurant-shelf") {
        Box(Modifier.padding(horizontal = 16.dp)) {
            HomeMerchantShelf(compact, imageBaseUrl, { "home-restaurant-${it.id}" }, onStore)
        }
    }
    items(restaurants.drop(compact.size), key = { "food-restaurant-${it.id}" }, contentType = { "restaurant" }) { store ->
        Column(Modifier.padding(horizontal = 16.dp).testTag("home-restaurant-${store.id}")) {
            StoreCard(store, imageBaseUrl, photoLed = onBrowse != null) { onStore(store) }
        }
    }
}

@Composable
internal fun HomeDiscoveryHeading(title: Int, onBrowse: (() -> Unit)? = null, actionLabel: Int = R.string.home_view_all_restaurants) {
    if (onBrowse == null) {
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
    } else {
        val action: @Composable () -> Unit = {
            TextButton(onClick = onBrowse) {
                Text(stringResource(actionLabel))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, Modifier.padding(start = 4.dp).size(20.dp))
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth < 280.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)) {
                Column(Modifier.fillMaxWidth()) {
                    Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
                    Box(Modifier.align(Alignment.End)) { action() }
                }
            } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                action()
            }
        }
    }
}
