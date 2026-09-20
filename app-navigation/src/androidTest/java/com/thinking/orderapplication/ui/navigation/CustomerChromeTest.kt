package com.thinking.orderapplication.ui.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.home.CustomerHomeRoute
import com.thinking.orderapplication.ui.notifications.NotificationInboxScreen
import com.thinking.orderapplication.ui.notifications.NotificationInboxUiState
import com.thinking.orderapplication.ui.product.list.ProductListScreen
import com.thinking.orderapplication.ui.product.list.ProductListUiState
import com.thinking.orderapplication.ui.store.list.StoreListScreen
import com.thinking.orderapplication.ui.store.list.StoreListUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CustomerChromeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun bottomBarUsesFiveFinalLabelsAndSelectedSemantics() {
        composeRule.setContent {
            MaterialTheme {
                CustomerScaffold(
                    showBottomBar = true,
                    selectedDestination = CustomerBottomDestination.HOME,
                    onDestination = {},
                ) {}
            }
        }

        listOf("Home", "Search", "Orders", "Updates", "Profile").forEach {
            composeRule.onNodeWithText(it).assertExists()
        }
        composeRule.onNodeWithText("Notifications").assertDoesNotExist()
        composeRule.onNodeWithText("Home").assertIsSelected()
    }

    @Test
    fun sharedCartActionExposesBadgeAndAccessibleCount() {
        var clicks = 0
        composeRule.setContent {
            MaterialTheme { CartTopBarAction(itemCount = 3, onClick = { clicks++ }) }
        }

        composeRule.onNodeWithContentDescription("Cart, 3 items")
            .assertHasClickAction()
            .performClick()
        composeRule.onNodeWithText("3").assertExists()
        assertEquals(1, clicks)
    }

    @Test
    fun homeHasBrowseChromeWithoutDuplicatePermanentActions() {
        composeRule.setContent {
            MaterialTheme {
                CustomerHomeRoute(
                    applicationName = "FoodNest",
                    lastSelectedChannel = null,
                    onSelectChannel = {},
                    cartItemCount = 0,
                    onCart = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Cart").assertExists()
        composeRule.onNodeWithText("Orders").assertDoesNotExist()
        composeRule.onNodeWithText("Profile").assertDoesNotExist()
        composeRule.onNodeWithText("Notifications").assertDoesNotExist()
        composeRule.onNodeWithText("Log out").assertDoesNotExist()
    }

    @Test
    fun inboxUsesUpdatesTitleWithoutDuplicateBackOrBell() {
        composeRule.setContent {
            MaterialTheme {
                NotificationInboxScreen(
                    state = NotificationInboxUiState(loading = false),
                    onNotification = {},
                    onReadAll = {},
                    onRetry = {},
                    onLoadMore = {},
                )
            }
        }

        composeRule.onNodeWithText("Updates").assertExists()
        composeRule.onNodeWithText("No updates yet.").assertExists()
        composeRule.onNodeWithText("Back").assertDoesNotExist()
        composeRule.onNodeWithText("Notifications").assertDoesNotExist()
    }

    @Test
    fun customerStoreHeaderKeepsCartAndHidesLegacyAccountActions() {
        composeRule.setContent {
            MaterialTheme {
                StoreListScreen(
                    state = StoreListUiState(isLoading = false),
                    imageBaseUrl = "",
                    onStoreClick = {},
                    onRetry = {},
                    onLegacyProducts = {},
                    onCartClick = {},
                    onProfileClick = {},
                    onLogout = {},
                    cartItemCount = 2,
                    showLegacyAccountActions = false,
                )
            }
        }

        composeRule.onNodeWithContentDescription("Cart, 2 items").assertExists()
        composeRule.onNodeWithText("Profile").assertDoesNotExist()
        composeRule.onNodeWithText("Logout").assertDoesNotExist()
    }

    @Test
    fun customerProductHeaderKeepsCartAndHidesPermanentShortcuts() {
        composeRule.setContent {
            MaterialTheme {
                ProductListScreen(
                    state = ProductListUiState(isLoading = false),
                    imageBaseUrl = "",
                    onProductClick = {},
                    onRetry = {},
                    onLogout = {},
                    onCartClick = {},
                    onOrdersClick = {},
                    onWishlistClick = {},
                    onProfileClick = {},
                    cartItemCount = 4,
                    showLegacyAccountActions = false,
                )
            }
        }

        composeRule.onNodeWithContentDescription("Cart, 4 items").assertExists()
        listOf("Profile", "Orders", "Wishlist", "Logout").forEach {
            composeRule.onNodeWithText(it).assertDoesNotExist()
        }
    }
}
