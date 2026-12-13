package com.thinking.orderapplication.ui.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.notification.AppNotification
import com.thinking.orderapplication.domain.notification.NotificationType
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
import java.math.BigDecimal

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
    fun foodHomeBarUsesAggregateBadgeAndAnIndependentCartAction() {
        val destinations = mutableListOf<CustomerBottomDestination>()
        var cartClicks = 0
        composeRule.setContent {
            MaterialTheme {
                CustomerScaffold(
                    showBottomBar = true,
                    selectedDestination = CustomerBottomDestination.HOME,
                    onDestination = { destinations += it },
                    foodHomeCartCount = 3,
                    onFoodHomeCart = { cartClicks++ },
                ) {}
            }
        }

        composeRule.onNodeWithText("Updates").assertDoesNotExist()
        composeRule.onNodeWithText("Home").assertIsSelected()
        composeRule.onNodeWithContentDescription("Cart, 3 items across FOOD and MARKET").assertHasClickAction().performClick()
        composeRule.onNodeWithText("3", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Orders").performClick()
        composeRule.runOnIdle {
            assertEquals(1, cartClicks)
            assertEquals(listOf(CustomerBottomDestination.ORDERS), destinations)
        }
    }

    @Test
    fun homeUsesCompactScopedCommerceControlsWithoutDuplicatePermanentActions() {
        val browsed = mutableListOf<OrderChannel>()
        var category: String? = null
        composeRule.setContent {
            MaterialTheme {
                CustomerHomeRoute(
                    deliveryAddress = "Home · Park Street, Kolkata",
                    onDeliveryAddress = {},
                    onBrowse = { browsed += it },
                    onSearch = {},
                    cartItemCount = 0,
                    onCart = {},
                    onFoodCategory = { category = it },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Cart").assertExists()
        composeRule.onNodeWithContentDescription("Delivery address").assertExists()
        composeRule.onNodeWithText("Home · Park Street, Kolkata").assertExists()
        composeRule.onNodeWithContentDescription("Food mode").assertIsSelected()
        composeRule.onNodeWithText("Search restaurants or dishes").assertExists()
        composeRule.onNodeWithText("Biryani").performClick()
        assertEquals("Biryani", category)
        assertEquals(emptyList<OrderChannel>(), browsed)
        composeRule.onNodeWithContentDescription("Market mode").performClick()
        composeRule.onNodeWithContentDescription("Market mode").assertIsSelected()
        composeRule.onNodeWithText("Search groceries or products").assertExists()
        composeRule.onNodeWithText("Vegetables").assertExists()
        composeRule.onNodeWithText("What would you like to order?").assertDoesNotExist()
        composeRule.onNodeWithText("Orders").assertDoesNotExist()
        composeRule.onNodeWithText("Profile").assertDoesNotExist()
        composeRule.onNodeWithText("Notifications").assertDoesNotExist()
        composeRule.onNodeWithText("Log out").assertDoesNotExist()
    }

    @Test
    fun searchUsesCompactFiltersAndProductRowsWithoutChangingCallbacks() {
        var openedProduct: Long? = null
        composeRule.setContent {
            MaterialTheme {
                CustomerSearchScreen(
                    state = CustomerSearchUiState(
                        products = listOf(Product(
                            id = 9,
                            name = "Rohu Fish",
                            description = "Fresh fish",
                            price = BigDecimal("300.00"),
                            stock = 4,
                            createdAt = null,
                            updatedAt = null,
                            active = true,
                            storeName = "QA Fish Market",
                            orderChannel = OrderChannel.MARKET,
                        )),
                        isLoading = false,
                    ),
                    cartItemCount = 2,
                    onCart = {},
                    onQuery = {},
                    onFilter = {},
                    onRetry = {},
                    onStore = {},
                    onProduct = { openedProduct = it.id },
                    onScroll = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Search food, grocery, fish…").assertExists()
        listOf("All", "Food").forEach { composeRule.onNodeWithText(it).assertExists() }
        composeRule.onAllNodesWithText("Market")[0].assertExists()
        composeRule.onNodeWithContentDescription("Cart, 2 items").assertExists()
        composeRule.onNodeWithContentDescription("All results").assertExists()
        composeRule.onNodeWithContentDescription("Food filter").assertExists()
        composeRule.onNodeWithContentDescription("Market filter").assertExists()
        composeRule.onNodeWithContentDescription("Market product").assertExists()
        composeRule.onNodeWithText("Rohu Fish").performClick()
        assertEquals(9L, openedProduct)
    }

    @Test
    fun searchUsesMarketStoreSemanticIconWithoutChangingStoreCallback() {
        var openedStore: Long? = null
        composeRule.setContent {
            MaterialTheme {
                CustomerSearchScreen(
                    state = CustomerSearchUiState(
                        stores = listOf(Store(
                            id = 7,
                            code = "DEMO-7",
                            name = "QA Fish Market",
                            type = StoreType.FISH_MARKET,
                            rawType = "FISH_MARKET",
                            description = "Fresh fish",
                            imageUrl = null,
                            active = true,
                            acceptingOrders = true,
                            minimumOrderAmount = BigDecimal.ZERO,
                            deliveryFee = BigDecimal.ZERO,
                            handlingFee = BigDecimal.ZERO,
                            estimatedPreparationMinutes = 10,
                            createdAt = null,
                            updatedAt = null,
                            orderChannel = OrderChannel.MARKET,
                        )),
                        isLoading = false,
                    ),
                    cartItemCount = 0,
                    onCart = {},
                    onQuery = {},
                    onFilter = {},
                    onRetry = {},
                    onStore = { openedStore = it.id },
                    onProduct = {},
                    onScroll = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Market store").assertExists()
        composeRule.onNodeWithText("QA Fish Market").performClick()
        assertEquals(7L, openedStore)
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
    fun updatesUseSemanticUnreadRowsAndKeepOpenCallback() {
        var openedId: String? = null
        composeRule.setContent {
            MaterialTheme {
                NotificationInboxScreen(
                    state = NotificationInboxUiState(
                        notifications = listOf(AppNotification(
                            id = "update-1",
                            type = NotificationType.CUSTOMER_ORDER_OUT_FOR_DELIVERY,
                            title = "Order out for delivery",
                            body = "Demo Restaurant · Order #1234",
                            orderId = 1234,
                            orderChannel = OrderChannel.FOOD,
                            read = false,
                            createdAt = "2026-09-20T10:00:00Z",
                        )),
                        unreadCount = 1,
                        loading = false,
                    ),
                    onNotification = { openedId = it.id },
                    onReadAll = {},
                    onRetry = {},
                    onLoadMore = {},
                )
            }
        }

        composeRule.onNodeWithText("Out for delivery").assertExists().performClick()
        composeRule.onNodeWithText("Demo Restaurant · Order #1234").assertExists()
        composeRule.onNodeWithContentDescription("Out for delivery").assertExists()
        composeRule.onNodeWithContentDescription("Unread").assertExists()
        composeRule.onNodeWithText("Mark all read").assertExists()
        assertEquals("update-1", openedId)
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
