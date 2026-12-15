package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.ui.product.details.ProductDisclosureState
import com.thinking.orderapplication.ui.product.details.ProductDetailsScreen
import com.thinking.orderapplication.ui.product.details.ProductDetailsUiState
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogScreen
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogUiState
import com.thinking.orderapplication.ui.store.list.StoreListScreen
import com.thinking.orderapplication.ui.store.list.StoreListUiState
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FoodConnectedAccessibilityTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun foodDestinationsKeepDisclosuresAndActionsReachableAtLargeFontInRtl() {
        val page = mutableStateOf(0)
        val updatesOpened = mutableListOf<Int>()
        val openUpdates: () -> Unit = { updatesOpened.add(page.value) }
        val store = Store(
            id = 49, code = "SYNTHETIC", name = "Demo Biryani Kitchen",
            type = StoreType.RESTAURANT, rawType = "RESTAURANT", description = null, imageUrl = null,
            active = true, acceptingOrders = true, minimumOrderAmount = BigDecimal.ZERO,
            deliveryFee = BigDecimal.TEN, handlingFee = BigDecimal.ZERO, estimatedPreparationMinutes = 20,
            createdAt = null, updatedAt = null, orderChannel = OrderChannel.FOOD,
        )
        val product = Product(
            id = 91, name = "Vegetable biryani", description = "Synthetic menu item for testing",
            price = BigDecimal.TEN, stock = 5, active = true, createdAt = null, updatedAt = null,
            orderChannel = OrderChannel.FOOD,
        )
        val legalName = "Synthetic QA long supplier name for connected screen verification"
        val registration = "100000000006002"
        rule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f),
                LocalLayoutDirection provides LayoutDirection.Rtl,
            ) {
                Box(Modifier.width(320.dp)) {
                    when (page.value) {
                        0 -> StoreListScreen(
                            StoreListUiState(isLoading = false, stores = listOf(store)), "",
                            onStoreClick = { page.value = 1 }, onRetry = {}, onLegacyProducts = {},
                            onCartClick = {}, onProfileClick = {}, onLogout = {}, showLegacyAccountActions = false,
                            bazaarilla = true, onUpdates = openUpdates,
                        )
                        1 -> StoreCatalogScreen(
                            state = StoreCatalogUiState(
                                disclosures = mapOf("legalName" to legalName, "foodRegistration" to registration),
                                isLoading = false, store = store, products = listOf(product),
                            ),
                            imageBaseUrl = "", onBack = { page.value = 0 }, onProductClick = { page.value = 2 },
                            onCartClick = {}, onCategorySelected = {}, onRetry = {}, onLoadMore = {}, bazaarilla = true,
                            onUpdates = openUpdates,
                        )
                        2 -> ProductDetailsScreen(
                            imageBaseUrl = "", state = ProductDetailsUiState(
                                isLoading = false, product = product,
                                disclosures = ProductDisclosureState.Verified(mapOf("ingredients" to "Rice and vegetables")),
                            ),
                            onBack = { page.value = 1 }, onRetry = {}, onDecreaseQuantity = {}, onIncreaseQuantity = {},
                            onAddToCart = {}, onSelectVariant = {}, onViewCart = {}, onOpenWishlist = {},
                            wishlistContent = { _, _ -> }, reviewsContent = {}, bazaarilla = true,
                            onUpdates = openUpdates,
                        )
                    }
                }
            }
        }
        assertUpdatesHeader()
        rule.onNodeWithText(store.name).assertIsDisplayed().performClick()
        assertUpdatesHeader()
        rule.onNodeWithText("Legal supplier: $legalName").assertIsDisplayed()
        rule.onNodeWithText("Verified FSSAI: $registration").assertIsDisplayed()
        rule.onNodeWithText(product.name).performScrollTo().assertIsDisplayed().performClick()
        assertUpdatesHeader()
        rule.runOnIdle { assertEquals(listOf(0, 1, 2), updatesOpened) }
        rule.onNodeWithText("Rice and vegetables").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Increase quantity").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Back").performClick()
        rule.onNodeWithText("Verified FSSAI: $registration").assertIsDisplayed()
    }

    private fun assertUpdatesHeader() {
        rule.onNodeWithContentDescription("Updates").assertIsDisplayed().assertHasClickAction().performClick()
        rule.onNodeWithContentDescription("Cart").assertDoesNotExist()
    }
}
