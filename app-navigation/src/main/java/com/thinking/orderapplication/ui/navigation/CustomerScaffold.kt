package com.thinking.orderapplication.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.thinking.orderapplication.app.navigation.R

internal enum class CustomerBottomDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    HOME(CustomerRoute.HOME, R.string.customer_nav_home, Icons.Filled.Home),
    SEARCH(CustomerRoute.SEARCH, R.string.customer_nav_search, Icons.Filled.Search),
    ORDERS(CustomerRoute.ACCOUNT_ORDERS, R.string.customer_nav_orders, Icons.AutoMirrored.Filled.List),
    NOTIFICATIONS(CustomerRoute.NOTIFICATIONS, R.string.customer_nav_updates, Icons.Filled.Notifications),
    PROFILE(CustomerRoute.PROFILE, R.string.customer_nav_profile, Icons.Filled.Person),
}

@Composable
internal fun CustomerScaffold(
    showBottomBar: Boolean,
    selectedDestination: CustomerBottomDestination,
    onDestination: (CustomerBottomDestination) -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
            ) {
                NavigationBar {
                    CustomerBottomDestination.entries.forEach { destination ->
                        val label = stringResource(destination.labelRes)
                        NavigationBarItem(
                            selected = selectedDestination == destination,
                            onClick = { onDestination(destination) },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { Text(label) },
                            alwaysShowLabel = true,
                        )
                    }
                }
            }
        },
        content = content,
    )
}

internal fun isCustomerBottomBarRoute(route: String?): Boolean = route in setOf(
    CustomerRoute.HOME,
    CustomerRoute.SEARCH,
    CustomerRoute.ACCOUNT_ORDERS,
    CustomerRoute.NOTIFICATIONS,
    CustomerRoute.PROFILE,
    CustomerRoute.STORES,
    CustomerRoute.STORE_CATALOG,
    CustomerRoute.PRODUCTS,
    CustomerRoute.PRODUCT,
)

internal fun isCustomerTopCartRoute(route: String?): Boolean = route in setOf(
    CustomerRoute.HOME,
    CustomerRoute.SEARCH,
    CustomerRoute.STORES,
    CustomerRoute.STORE_CATALOG,
    CustomerRoute.PRODUCTS,
    CustomerRoute.PRODUCT,
    CustomerRoute.WISHLIST,
    CustomerRoute.ACCOUNT_WISHLIST,
)
