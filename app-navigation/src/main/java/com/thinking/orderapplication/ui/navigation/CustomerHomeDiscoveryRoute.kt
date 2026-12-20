package com.thinking.orderapplication.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.ui.home.CustomerHomeRoute
import com.thinking.orderapplication.ui.home.FoodHomeMenuActions

/** Root composes Home and catalog without a feature-to-feature dependency. */
@Composable
internal fun CustomerHomeDiscoveryRoute(
    deliveryAddress: String,
    onDeliveryAddress: () -> Unit,
    onBrowse: (OrderChannel) -> Unit,
    onSearch: (OrderChannel) -> Unit,
    cartItemCount: Int,
    onCart: (OrderChannel) -> Unit,
    imageBaseUrl: String,
    onStore: (Store) -> Unit,
    modifier: Modifier = Modifier,
    onProduct: (Product) -> Unit = {},
    initialChannel: OrderChannel = OrderChannel.FOOD,
    onBottomBarVisibilityChange: (Boolean) -> Unit = {},
    viewModel: HomeDiscoveryViewModel = hiltViewModel(),
    onRetryAddress: () -> Unit = {},
    onFoodOrderHistory: (() -> Unit)? = null,
    previewChannel: OrderChannel? = null,
    onPreviewChannelChange: ((OrderChannel) -> Unit)? = null,
    onFoodUpdates: (() -> Unit)? = null,
    foodHomeMenu: FoodHomeMenuActions? = null,
    marketViewModel: MarketHomeDiscoveryViewModel? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val marketState = marketViewModel?.state?.collectAsStateWithLifecycle()?.value
    val onRetry = {
        viewModel.retry()
        onRetryAddress()
    }
    val browseRestaurants = onFoodOrderHistory?.let { { onBrowse(OrderChannel.FOOD) } }
    CustomerHomeRoute(
        deliveryAddress = deliveryAddress,
        onDeliveryAddress = onDeliveryAddress,
        onBrowse = onBrowse,
        onSearch = onSearch,
        cartItemCount = cartItemCount,
        onCart = onCart,
        initialChannel = initialChannel,
        onBottomBarVisibilityChange = onBottomBarVisibilityChange,
        modifier = modifier,
        foodCategoryNames = state.categoryNames,
        selectedFoodCategory = state.selectedCategory,
        onFoodCategory = viewModel::selectCategory,
        onChannelVisible = { channel ->
            viewModel.ensureLoaded(channel)
            marketViewModel?.ensureLoaded(channel)
        },
        foodResultsReady = state.global?.ready ?: state.resultsReady,
        foodCategoryContent = state.global?.let { global ->
            { onCategorySelected ->
                GlobalDiscoveryControls(global, viewModel::selectGlobalCategory, viewModel::selectResultKind,
                    illustrated = browseRestaurants != null, onCategorySelected = onCategorySelected)
            }
        },
        foodScrollKey = state.global?.queryKey,
        onFoodOrderHistory = onFoodOrderHistory,
        previewChannel = previewChannel,
        onPreviewChannelChange = onPreviewChannelChange,
        onFoodUpdates = onFoodUpdates,
        foodHomeMenu = foodHomeMenu,
        marketResultsReady = marketState?.ready ?: true,
        marketResultKeys = marketState?.itemKeys().orEmpty(),
        marketResults = {
            if (marketState != null) marketHomeDiscovery(
                marketState, imageBaseUrl, marketViewModel::retry,
                onBrowse = { onBrowse(OrderChannel.MARKET) },
                onSearch = { onSearch(OrderChannel.MARKET) },
                onStore = onStore, onProduct = onProduct,
            )
        },
        foodResults = {
            val global = state.global
            if (global == null) homeDiscoveryResults(state, imageBaseUrl, onRetry, onStore, onBrowse = browseRestaurants)
            else globalDiscoveryResults(global, imageBaseUrl, onRetry, viewModel::loadMore, onProduct, onStore, onBrowse = browseRestaurants)
        },
        remainingFoodResults = {
            val global = state.global
            if (global == null) homeDiscoveryResults(state, imageBaseUrl, onRetry, onStore, remaining = true, onBrowse = browseRestaurants)
            else globalDiscoveryResults(
                global, imageBaseUrl, onRetry, viewModel::loadMore, onProduct, onStore,
                remaining = true, onBrowse = browseRestaurants,
            )
        },
    )
}
