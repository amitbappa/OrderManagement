package com.thinking.orderapplication.ui.wishlist

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Wishlist
import com.thinking.orderapplication.domain.model.WishlistItem
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WishlistScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun restrictedWishlistShowsAnErrorAndSuccessfulRetryShowsEmptyState() {
        val state = mutableStateOf(
            WishlistUiState(isLoading = false, errorMessage = "Wishlist is unavailable on this connection."),
        )
        composeRule.setContent {
            MaterialTheme {
                WishlistScreen(
                    state = state.value,
                    onBack = {},
                    onContinueShopping = {},
                    onProductClick = {},
                    onViewCart = {},
                    onRetry = { state.value = WishlistUiState(isLoading = false, wishlist = Wishlist(1, 2, emptyList(), 0)) },
                    onRefresh = {},
                    onRemove = {},
                    onAddToCart = {},
                )
            }
        }

        composeRule.onNodeWithText("Wishlist is unavailable on this connection.").assertIsDisplayed()
        composeRule.onNodeWithText("Your wishlist is empty.").assertDoesNotExist()
        composeRule.onNodeWithText("Retry").performClick()
        composeRule.onNodeWithText("Your wishlist is empty.").assertIsDisplayed()
        composeRule.onNodeWithText("Wishlist is unavailable on this connection.").assertDoesNotExist()
    }

    @Test
    fun customerWishlistUsesCompactChromeSemanticFiltersAndItemActions() {
        var backClicks = 0
        var refreshClicks = 0
        var cartChannel: OrderChannel? = OrderChannel.UNKNOWN
        var selectedFilter: WishlistFilter? = null
        var addClicks = 0
        var removeClicks = 0

        composeRule.setContent {
            MaterialTheme {
                WishlistScreen(
                    state = WishlistUiState(
                        isLoading = false,
                        wishlist = Wishlist(
                            id = 1,
                            userId = 2,
                            items = listOf(WishlistItem(
                                id = 3,
                                productId = 4,
                                productName = "Rohu Fish",
                                description = "Fresh fish for curry",
                                price = BigDecimal("80.00"),
                                stock = 118,
                                active = true,
                                inStock = true,
                                addedAt = null,
                                orderChannel = OrderChannel.MARKET,
                                selectedVariantId = 5,
                                selectedVariantName = "500 g",
                            )),
                            totalItems = 1,
                        ),
                        filter = WishlistFilter.ALL,
                        showFilters = true,
                    ),
                    onBack = { backClicks++ },
                    onContinueShopping = {},
                    onProductClick = {},
                    onViewCart = { cartChannel = it },
                    cartItemCount = 9,
                    onRetry = {},
                    onRefresh = { refreshClicks++ },
                    onRemove = { removeClicks++ },
                    onAddToCart = { addClicks++ },
                    onFilterSelected = { selectedFilter = it },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithContentDescription("Cart, 9 items").performClick()
        composeRule.onNodeWithContentDescription("Refresh wishlist").performClick()
        assertEquals(1, backClicks)
        assertNull(cartChannel)
        assertEquals(1, refreshClicks)

        composeRule.onNodeWithText("All").assertIsSelected()
        composeRule.onNodeWithContentDescription("Food wishlist filter").assertExists()
        composeRule.onNodeWithContentDescription("Market wishlist filter").assertExists()
        val marketFilter = composeRule.onNodeWithText("Market")
        val marketBounds = marketFilter.fetchSemanticsNode().boundsInRoot
        assertTrue("Market must remain on one horizontal line", marketBounds.width > marketBounds.height)
        marketFilter.performClick()
        assertEquals(WishlistFilter.MARKET, selectedFilter)

        composeRule.onNodeWithText("Rohu Fish").assertExists()
        composeRule.onNodeWithText("Variant · 500 g").assertExists()
        composeRule.onNodeWithText("Fresh fish for curry").assertExists()
        composeRule.onNodeWithText("In stock · 118").assertExists()
        composeRule.onNodeWithText("Price:", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Remove").performClick()
        composeRule.onNodeWithText("Add to cart").performClick()
        assertEquals(1, removeClicks)
        assertEquals(1, addClicks)
    }
}
