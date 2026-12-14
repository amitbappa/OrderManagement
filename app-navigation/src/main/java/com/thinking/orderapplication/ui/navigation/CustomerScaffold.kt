package com.thinking.orderapplication.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.thinking.orderapplication.app.navigation.R
import com.thinking.orderapplication.ui.common.CartBadgeIcon
import com.thinking.orderapplication.ui.common.BazaarillaNavigationBar
import com.thinking.orderapplication.ui.common.bazaarillaNavigationItemColors
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme

internal enum class CustomerBottomDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val outline: ImageVector = icon,
) {
    HOME(CustomerRoute.HOME, R.string.customer_nav_home, Icons.Filled.Home),
    SEARCH(CustomerRoute.SEARCH, R.string.customer_nav_search, Icons.Filled.Search, Icons.Outlined.Search),
    ORDERS(CustomerRoute.ACCOUNT_ORDERS, R.string.customer_nav_orders, Icons.AutoMirrored.Filled.List, Icons.AutoMirrored.Outlined.List),
    NOTIFICATIONS(CustomerRoute.NOTIFICATIONS, R.string.customer_nav_updates, Icons.Filled.Notifications),
    PROFILE(CustomerRoute.PROFILE, R.string.customer_nav_profile, Icons.Filled.Person, Icons.Outlined.Person),
}

@Composable
internal fun CustomerScaffold(
    showBottomBar: Boolean,
    selectedDestination: CustomerBottomDestination,
    onDestination: (CustomerBottomDestination) -> Unit,
    foodHomeCartCount: Int? = null,
    onFoodHomeCart: () -> Unit = {},
    bazaarillaDestination: Boolean = false,
    content: @Composable (PaddingValues) -> Unit,
) {
    val bazaarilla = foodHomeCartCount != null || bazaarillaDestination
    Scaffold(
        containerColor = if (bazaarilla) BazaarillaDesign.background else MaterialTheme.colorScheme.background,
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
            ) {
                BazaarillaTheme(enabled = bazaarilla) {
                    val colors = if (bazaarilla) bazaarillaNavigationItemColors() else NavigationBarItemDefaults.colors()
                    val items: @Composable RowScope.() -> Unit = {
                        CustomerBottomDestination.entries.forEach { destination ->
                            if (foodHomeCartCount != null && destination == CustomerBottomDestination.ORDERS) {
                                val cartLabel = stringResource(R.string.customer_nav_cart)
                                val count = foodHomeCartCount.coerceAtLeast(0)
                                val cartDescription = pluralStringResource(R.plurals.customer_nav_cart_total, count, count)
                                NavigationBarItem(
                                    selected = false,
                                    onClick = onFoodHomeCart,
                                    modifier = Modifier.semantics { contentDescription = cartDescription },
                                    icon = {
                                        CartBadgeIcon(
                                            count,
                                            contentDescription = null,
                                            badgeColor = MaterialTheme.colorScheme.primary,
                                            outlined = true,
                                        )
                                    },
                                    label = { Text(cartLabel) },
                                    colors = colors,
                                )
                            }
                            if (foodHomeCartCount == null || destination != CustomerBottomDestination.NOTIFICATIONS) {
                                val label = stringResource(destination.labelRes)
                                NavigationBarItem(
                                    selected = selectedDestination == destination,
                                    onClick = { onDestination(destination) },
                                    icon = {
                                        val icon = if (bazaarilla && selectedDestination != destination) destination.outline else destination.icon
                                        Icon(icon, contentDescription = null)
                                    },
                                    label = { Text(label) },
                                    alwaysShowLabel = true,
                                    colors = colors,
                                )
                            }
                        }
                    }
                    if (bazaarilla) BazaarillaNavigationBar(items) else NavigationBar(content = items)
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
