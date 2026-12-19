package com.thinking.orderapplication.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
    foodCartCount: Int? = null,
    onFoodCart: () -> Unit = {},
    bazaarillaOrders: Boolean = false,
    bazaarillaSearch: Boolean = false,
    bazaarillaMarket: Boolean = false,
    content: @Composable (PaddingValues) -> Unit,
) {
    val bazaarilla = foodCartCount != null || bazaarillaOrders || bazaarillaSearch || bazaarillaMarket
    val visibility = remember { MutableTransitionState(showBottomBar) }
    visibility.targetState = showBottomBar
    var restoreCartFocus by remember { mutableStateOf(false) }
    var cartHidden by remember { mutableStateOf(false) }
    LaunchedEffect(showBottomBar) {
        if (!showBottomBar && restoreCartFocus) cartHidden = true
    }
    var contentInsets = ScaffoldDefaults.contentWindowInsets
    if (visibility.currentState || visibility.targetState) {
        contentInsets = contentInsets.exclude(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
    }
    // Compose content before navigation so sequential focus can exhaust the current content group,
    // including lazy items beyond the viewport, before moving to the tab group.
    Column(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.weight(1f).focusRestorer().focusGroup().semantics { isTraversalGroup = true },
            containerColor = if (bazaarilla) BazaarillaDesign.background else MaterialTheme.colorScheme.background,
            contentWindowInsets = contentInsets,
        ) { padding -> Box(Modifier.fillMaxSize()) { content(padding) } }
        AnimatedVisibility(
            visibleState = visibility,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
        ) {
            BazaarillaTheme(enabled = bazaarilla) {
                val destinations = if (foodCartCount == null) CustomerBottomDestination.entries
                else CustomerBottomDestination.entries.filter { it != CustomerBottomDestination.NOTIFICATIONS }
                val items = buildList<CustomerBottomDestination?> {
                    destinations.forEach { destination ->
                        if (foodCartCount != null && destination == CustomerBottomDestination.ORDERS) add(null)
                        add(destination)
                    }
                }
                val labels = items.map { stringResource(it?.labelRes ?: R.string.customer_nav_cart) }
                val colors = if (bazaarilla) bazaarillaNavigationItemColors() else NavigationBarItemDefaults.colors()
                BazaarillaNavigationBar(labels, bazaarilla) { index, labelLines ->
                    val destination = items[index]
                    val selected = destination == selectedDestination
                    val count = foodCartCount?.coerceAtLeast(0) ?: 0
                    val description = if (destination == null)
                        pluralStringResource(R.plurals.customer_nav_cart_total, count, count) else null
                    var focused by remember { mutableStateOf(false) }
                    val focusRequester = remember { FocusRequester() }
                    if (destination == null && showBottomBar && restoreCartFocus && cartHidden) {
                        LaunchedEffect(focusRequester) {
                            focusRequester.requestFocus()
                            restoreCartFocus = false
                            cartHidden = false
                        }
                    }
                    val focusColor = MaterialTheme.colorScheme.primary
                    val focusBorder = if (focused) Modifier.border(2.dp, focusColor, RoundedCornerShape(8.dp)) else Modifier
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (destination == null) {
                                restoreCartFocus = focused
                                cartHidden = false
                                onFoodCart()
                            } else onDestination(destination)
                        },
                        modifier = Modifier.focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused }.then(focusBorder)
                            .semantics {
                                if (description != null) contentDescription = description
                            },
                        icon = {
                            if (destination == null) {
                                CartBadgeIcon(count, null, MaterialTheme.colorScheme.primary, outlined = true)
                            } else {
                                val icon = if (bazaarilla && !selected) destination.outline else destination.icon
                                Icon(icon, contentDescription = null)
                            }
                        },
                        label = {
                            val style = MaterialTheme.typography.labelMedium
                            Text(
                                labels[index],
                                style = if (selected) style.copy(fontWeight = FontWeight.SemiBold) else style,
                                minLines = labelLines,
                                textAlign = TextAlign.Center,
                            )
                        },
                        colors = colors,
                    )
                }
            }
        }
    }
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
