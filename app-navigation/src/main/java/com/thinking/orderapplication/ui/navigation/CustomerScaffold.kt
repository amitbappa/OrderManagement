package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

internal enum class CustomerBottomDestination(
    val route: String,
    val label: String,
    val shortLabel: String,
) {
    HOME(CustomerRoute.HOME, "Home", "H"),
    SEARCH(CustomerRoute.SEARCH, "Search", "S"),
    ORDERS(CustomerRoute.ACCOUNT_ORDERS, "Orders", "O"),
    NOTIFICATIONS(CustomerRoute.NOTIFICATIONS, "Notifications", "N"),
    PROFILE(CustomerRoute.PROFILE, "Profile", "P"),
}

@Composable
internal fun CustomerScaffold(
    showBottomBar: Boolean,
    selectedDestination: CustomerBottomDestination,
    cartItemCount: Int,
    showCartShortcut: Boolean,
    onDestination: (CustomerBottomDestination) -> Unit,
    onCart: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    CustomerBottomDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = selectedDestination == destination,
                            onClick = { onDestination(destination) },
                            icon = { Text(destination.shortLabel) },
                            label = { Text(destination.label) },
                            alwaysShowLabel = true,
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showBottomBar && showCartShortcut) {
                FloatingActionButton(onClick = onCart) {
                    Text(if (cartItemCount > 0) "Cart ($cartItemCount)" else "Cart")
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

internal fun isCustomerCartShortcutRoute(route: String?): Boolean = route in setOf(
    CustomerRoute.HOME,
    CustomerRoute.SEARCH,
    CustomerRoute.STORES,
    CustomerRoute.STORE_CATALOG,
    CustomerRoute.PRODUCTS,
    CustomerRoute.PRODUCT,
)
