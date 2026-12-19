package com.thinking.orderapplication.ui.navigation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.test.platform.app.InstrumentationRegistry
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.ui.cart.CartScreen
import com.thinking.orderapplication.ui.cart.CartUiState
import com.thinking.orderapplication.ui.home.CustomerHomeRoute
import java.io.File
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CustomerHomeNavigationTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun foodDiscoveryAndUpdatesUseExistingActionsWhileMarketKeepsItsHeaderCart() {
        val preview = mutableStateOf(OrderChannel.FOOD)
        val actions = mutableListOf<String>()
        composeRule.setContent {
            MaterialTheme {
                CustomerHomeRoute(
                    deliveryAddress = "Home · Synthetic Demo Drop-off",
                    onDeliveryAddress = { actions += "address" },
                    onBrowse = { actions += "browse:${it.name}" },
                    onSearch = { actions += "search:${it.name}" },
                    cartItemCount = 3,
                    onCart = { actions += "cart:${it.name}" },
                    onFoodOrderHistory = { actions += "orders" },
                    previewChannel = preview.value,
                    onPreviewChannelChange = { preview.value = it },
                    onFoodUpdates = { actions += "updates" },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Updates").performClick()
        composeRule.onNodeWithContentDescription("Cart, 3 items").assertDoesNotExist()
        composeRule.onNodeWithText("Search restaurants or dishes").performClick()
        composeRule.onNodeWithText("Browse restaurants").performClick()
        composeRule.onNodeWithTag("home-content").performScrollToNode(hasText("View orders"))
        composeRule.onNodeWithText("View orders").performClick()
        composeRule.onNodeWithContentDescription("Market mode").performClick()
        composeRule.onNodeWithContentDescription("Updates").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cart, 3 items").performClick()
        composeRule.runOnIdle {
            assertEquals(OrderChannel.MARKET, preview.value)
            assertEquals(listOf("updates", "search:FOOD", "browse:FOOD", "orders", "cart:MARKET"), actions)
        }
    }

    @Test
    fun foodDeliveryActionsRemainSeparateAtLargeFontInRtl() {
        var addressClicks = 0
        var updatesClicks = 0
        composeRule.setContent {
            val density = LocalDensity.current.density
            MaterialTheme {
                CompositionLocalProvider(
                    LocalDensity provides Density(density, fontScale = 2f),
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                ) {
                    Box(Modifier.width(320.dp)) {
                        CustomerHomeRoute(
                            deliveryAddress = "Home · Synthetic Demo Drop-off",
                            onDeliveryAddress = { addressClicks++ },
                            onBrowse = {}, onSearch = {}, cartItemCount = 0, onCart = {},
                            onFoodOrderHistory = {}, onFoodUpdates = { updatesClicks++ },
                        )
                    }
                }
            }
        }

        val address = composeRule.onNodeWithContentDescription("Delivery address").assertIsDisplayed()
        val bell = composeRule.onNodeWithContentDescription("Updates").assertIsDisplayed()
        assertFalse(address.fetchSemanticsNode().boundsInRoot.overlaps(bell.fetchSemanticsNode().boundsInRoot))
        address.performClick()
        bell.performClick()
        composeRule.runOnIdle {
            assertEquals(1, addressClicks)
            assertEquals(1, updatesClicks)
        }
    }

    @Test
    fun cartAndSearchUseDisplayedModeWithoutBrowsingOrMutatingCommerce() {
        val carts = mutableListOf<OrderChannel>()
        val searches = mutableListOf<OrderChannel>()
        val browsed = mutableListOf<OrderChannel>()
        composeRule.setContent {
            MaterialTheme {
                CustomerHomeRoute(
                    deliveryAddress = "Home · Park Street, Kolkata",
                    onDeliveryAddress = {},
                    onBrowse = { browsed += it },
                    onSearch = { searches += it },
                    cartItemCount = 3,
                    onCart = { carts += it },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Cart, 3 items").performClick()
        composeRule.onNodeWithText("Search restaurants or dishes").performClick()
        composeRule.onNodeWithContentDescription("Market mode").performClick()
        composeRule.onNodeWithContentDescription("Market mode").assertIsSelected()
        composeRule.onNodeWithContentDescription("Cart, 3 items").performClick()
        composeRule.onNodeWithText("Search groceries or products").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(OrderChannel.FOOD, OrderChannel.MARKET), carts)
            assertEquals(carts, searches)
            assertTrue(browsed.isEmpty())
        }
        composeRule.onNodeWithText("Vegetables").performClick()
        assertEquals(listOf(OrderChannel.MARKET), browsed)
    }

    @Test
    fun bothModeScrollPositionsAndSelectionSurviveSavedInstanceRestoration() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            MaterialTheme {
                CustomerHomeRoute(
                    deliveryAddress = "Home · Park Street, Kolkata",
                    onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                    cartItemCount = 0, onCart = {},
                )
            }
        }
        val list = composeRule.onNodeWithTag("home-content")
        list.performScrollToIndex(3)
        val foodPosition = list.scrollPosition()
        assertTrue(foodPosition > 0f)
        composeRule.onNodeWithContentDescription("Market mode").performClick()
        assertEquals(0f, list.scrollPosition(), 0.01f)
        list.performScrollToIndex(1)
        val marketPosition = list.scrollPosition()
        assertTrue(marketPosition > 0f)
        composeRule.onNodeWithContentDescription("Food mode").performClick()
        assertEquals(foodPosition, list.scrollPosition(), 0.01f)
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithContentDescription("Food mode").assertIsSelected()
        assertEquals(foodPosition, list.scrollPosition(), 0.01f)
        composeRule.onNodeWithContentDescription("Market mode").performClick()
        assertEquals(marketPosition, list.scrollPosition(), 0.01f)
    }

    @Test
    fun wideHeaderKeepsAddressModeAndCartInOneRow() {
        header(width = 600, fontScale = 1f)
        val address = composeRule.onNodeWithContentDescription("Delivery address").fetchSemanticsNode().boundsInRoot
        val food = composeRule.onNodeWithContentDescription("Food mode").fetchSemanticsNode().boundsInRoot
        val cart = composeRule.onNodeWithContentDescription("Cart").fetchSemanticsNode().boundsInRoot
        assertEquals(address.center.y, food.center.y, 1f)
        assertEquals(address.center.y, cart.center.y, 1f)
        assertFalse(address.overlaps(food))
        assertFalse(food.overlaps(cart))
        screenshot("home-header-wide")
    }

    @Test
    fun narrowLargeFontHeaderWrapsWithoutClippingControlsAndRestoresPreferredMode() {
        header(width = 320, fontScale = 2f, initialChannel = OrderChannel.MARKET)
        composeRule.onNodeWithContentDescription("Market mode").assertIsSelected()
        val address = composeRule.onNodeWithContentDescription("Delivery address").fetchSemanticsNode().boundsInRoot
        val food = composeRule.onNodeWithContentDescription("Food mode").fetchSemanticsNode().boundsInRoot
        val market = composeRule.onNodeWithContentDescription("Market mode").fetchSemanticsNode().boundsInRoot
        val cart = composeRule.onNodeWithContentDescription("Cart").fetchSemanticsNode().boundsInRoot
        assertTrue(address.bottom <= food.top)
        assertFalse(food.overlaps(market))
        assertFalse(address.overlaps(cart))
        screenshot("home-header-narrow-large-font")
        for (label in listOf("Food", "Market", "Search groceries or products")) {
            val layouts = mutableListOf<TextLayoutResult>()
            composeRule.onNodeWithText(label).assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val result = layouts.single()
            // Compose may retain a wider paragraph constraint while the visible glyphs fit.
            // Check the actual rendered lines rather than that cached paragraph width.
            for (line in 0 until result.lineCount) {
                assertFalse(result.isLineEllipsized(line))
                assertTrue("$label line $line exceeds its width", result.getLineRight(line) <= result.size.width + 1f)
                assertTrue("$label line $line exceeds its height", result.getLineBottom(line) <= result.size.height + 1f)
            }
        }
        composeRule.onNodeWithContentDescription("Cart").assertIsDisplayed()
    }

    @Test
    fun phoneHeaderKeepsControlsInOneRowAtFractionalDensityAndRtl() {
        header(width = 393, fontScale = 1f, density = 2.75f, direction = LayoutDirection.Rtl)
        val address = composeRule.onNodeWithContentDescription("Delivery address").fetchSemanticsNode().boundsInRoot
        val food = composeRule.onNodeWithContentDescription("Food mode").fetchSemanticsNode().boundsInRoot
        val market = composeRule.onNodeWithContentDescription("Market mode").fetchSemanticsNode().boundsInRoot
        val cart = composeRule.onNodeWithContentDescription("Cart").fetchSemanticsNode().boundsInRoot
        assertEquals(address.center.y, food.center.y, 1f)
        assertEquals(address.center.y, market.center.y, 1f)
        assertFalse(address.overlaps(food))
        assertFalse(food.overlaps(market))
        assertFalse(market.overlaps(cart))
        assertTrue(address.left > food.left)
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText("Home · A very long delivery address, Park Street, Kolkata", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val result = layouts.single()
        // Latin addresses should keep their start visible even in RTL chrome.
        assertEquals(0f, result.getLineLeft(0), 1f)
        screenshot("home-header-phone-rtl")
        for (line in 0 until result.lineCount) {
            assertTrue("Address line $line starts outside its bounds", result.getLineLeft(line) >= -1f)
            // The final address line is intentionally allowed to ellipsize.
            if (!result.isLineEllipsized(line)) {
                assertTrue("Address line $line exceeds ${result.size.width}: ${result.getLineRight(line)}", result.getLineRight(line) <= result.size.width + 1f)
            }
        }
    }

    @Test
    fun homeStillReportsHideAndRevealOnVerticalGestures() {
        val visibility = mutableListOf<Boolean>()
        composeRule.setContent {
            MaterialTheme {
                CustomerHomeRoute(
                    deliveryAddress = "Home · Park Street, Kolkata",
                    onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                    cartItemCount = 0, onCart = {},
                    onBottomBarVisibilityChange = { visibility += it },
                )
            }
        }
        composeRule.onNodeWithTag("home-content").performTouchInput { swipeUp() }
        composeRule.runOnIdle { assertTrue(visibility.contains(false)); visibility.clear() }
        composeRule.onNodeWithTag("home-content").performTouchInput { swipeDown() }
        composeRule.runOnIdle { assertTrue(visibility.contains(true)) }
        composeRule.onNodeWithContentDescription("Market mode").assertIsDisplayed()
    }

    @Test
    fun searchOnlyAppliesExplicitHomeRequestsAndKeepsUserFilterOnReturn() {
        var visible by mutableStateOf(true)
        var requestedChannel by mutableStateOf<OrderChannel?>(OrderChannel.FOOD)
        var loads = 0
        val stores = object : StoreRepository {
        override suspend fun getDiscoveryMetadata(locale: String) = com.thinking.orderapplication.domain.common.ApiResult.Error("Disabled", 404, "DISCOVERY_NOT_ENABLED")
        override suspend fun getDiscoveryPage(categoryKey: String, kind: com.thinking.orderapplication.domain.model.DiscoveryResultKind, cursor: String?) = error("Legacy must not load global pages")

            override suspend fun getChannelCategories(channel: OrderChannel) = ApiResult.Success(emptyList<com.thinking.orderapplication.domain.model.Category>())
            override suspend fun getStores(channel: OrderChannel) = ApiResult.Success(emptyList<com.thinking.orderapplication.domain.model.Store>()).also { loads++ }
            override suspend fun getStore(storeId: Long, channel: OrderChannel) = ApiResult.Error("unused")
            override suspend fun getCategories(storeId: Long, channel: OrderChannel) = ApiResult.Success(emptyList<com.thinking.orderapplication.domain.model.Category>())
        }
        val products = object : ProductRepository {
            override suspend fun getProducts(channel: OrderChannel) = ApiResult.Success(emptyList<com.thinking.orderapplication.domain.model.Product>()).also { loads++ }
            override suspend fun getProduct(id: Long, channel: OrderChannel) = ApiResult.Error("unused")
            override suspend fun getStoreProducts(storeId: Long, channel: OrderChannel, categoryId: Long?, page: Int, size: Int) = ApiResult.Error("unused")
        }
        lateinit var viewModel: CustomerSearchViewModel
        val savedState = SavedStateHandle()
        composeRule.runOnIdle { viewModel = CustomerSearchViewModel(stores, products, savedState) }
        composeRule.setContent {
            MaterialTheme {
                if (visible) CustomerSearchRoute(
                    cartItemCount = 0, onCart = {}, onStore = {}, onProduct = {},
                    requestedChannel = requestedChannel,
                    onSearchRequestConsumed = { requestedChannel = null },
                    viewModel = viewModel,
                )
            }
        }
        composeRule.onNodeWithText("Food").assertIsSelected()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("fish")
        composeRule.onNodeWithText("All").performClick()
        composeRule.runOnIdle { visible = false }
        composeRule.runOnIdle { visible = true }
        composeRule.onNodeWithText("All").assertIsSelected()
        composeRule.onNodeWithText("fish").assertExists()
        composeRule.runOnIdle { requestedChannel = OrderChannel.MARKET }
        composeRule.onNodeWithText("Market").assertIsSelected()
        composeRule.onNodeWithText("Food").performClick()
        // Recreate the VM using saved state, as well as re-entering the actual route.
        composeRule.runOnIdle { visible = false }
        composeRule.runOnIdle {
            viewModel = CustomerSearchViewModel(stores, products, savedState)
            visible = true
        }
        composeRule.onNodeWithText("Food").assertIsSelected()
        composeRule.onNodeWithText("fish").assertExists()
        composeRule.runOnIdle {
            assertEquals(null, requestedChannel)
            assertEquals(8, loads) // Four initial loads per VM, none for filters/route re-entry.
        }
    }

    @Test
    fun customerCartBackAndEmptyCartBrowseHaveSeparateCallbacks() {
        var backs = 0
        var browses = 0
        composeRule.setContent {
            MaterialTheme {
                CartScreen(
                    state = CartUiState(isLoading = false, cart = Cart(null, emptyList(), BigDecimal.ZERO)),
                    onBackToProducts = { browses++ }, onBack = { backs++ },
                    onRetry = {}, onQuantityChange = { _, _ -> }, onRemove = {},
                    onRequestClearCart = {}, onConfirmClearCart = {}, onDismissClearCart = {},
                    onMessageShown = {}, onCheckout = {},
                )
            }
        }
        composeRule.onNodeWithText("Back").performClick()
        assertEquals(1, backs)
        assertEquals(0, browses)
        composeRule.onNodeWithText("Browse products").performClick()
        assertEquals(1, browses)
    }

    private fun header(
        width: Int,
        fontScale: Float,
        initialChannel: OrderChannel = OrderChannel.FOOD,
        density: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(density, fontScale),
                LocalLayoutDirection provides direction,
            ) {
                MaterialTheme {
                    // Measure the requested virtual width even when it exceeds the phone's pixel width.
                    BoxWithConstraints {
                        val fit = (maxWidth / width.dp).coerceAtMost(1f)
                        Box(Modifier.requiredWidth(width.dp).graphicsLayer(scaleX = fit, scaleY = fit).testTag("home-frame")) {
                            CustomerHomeRoute(
                                deliveryAddress = "Home · A very long delivery address, Park Street, Kolkata",
                                onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                                cartItemCount = 0, onCart = {}, initialChannel = initialChannel,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun SemanticsNodeInteraction.scrollPosition(): Float =
        fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    private fun screenshot(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val image = composeRule.onNodeWithTag("home-frame").captureToImage().asAndroidBitmap()
        File(context.getExternalFilesDir(null), "$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
