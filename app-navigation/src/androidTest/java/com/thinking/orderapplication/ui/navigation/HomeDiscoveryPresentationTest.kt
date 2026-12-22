package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductVariant
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.model.UnitType
import com.thinking.orderapplication.ui.home.CustomerHomeRoute
import java.io.File
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Native Compose fixtures with source-shaped, synthetic catalogue values. */
@OptIn(ExperimentalTestApi::class)
class HomeDiscoveryPresentationTest {
    @get:Rule val rule = createComposeRule()
    private val marketStores = (1L..3L).map { store(it, OrderChannel.MARKET) }
    private val foodStores = (4L..6L).map { store(it, OrderChannel.FOOD) }
    private val market = MarketHomeDiscoveryState(stores = marketStores,
        products = (101L..106L).map { id ->
            product(id, marketStores[(id - 101).toInt() % marketStores.size])
        }, storesLoading = false, productsLoading = false)
    private val food = HomeDiscoveryState(restaurants = foodStores, isLoading = false, resultsReady = true, global = null)

    @Composable
    private fun Home(channel: OrderChannel, state: MarketHomeDiscoveryState = market, events: MutableList<String> = mutableListOf()) {
        CustomerScaffold(showBottomBar = true, selectedDestination = CustomerBottomDestination.HOME,
            onDestination = {}, cartCount = 123, onCart = { events += "cart:${channel.name}" }) { padding ->
            CustomerHomeRoute("Home · Synthetic Discovery Drop-off, Kolkata", {}, { events += "browse:${it.name}" },
                { events += "search:${it.name}" }, 123, { events += "cart:${it.name}" },
                modifier = Modifier.padding(padding).consumeWindowInsets(padding), initialChannel = channel,
                onFoodOrderHistory = { events += "orders" }, onUpdates = { events += "updates" },
                foodResults = { homeDiscoveryResults(food, "https://example.invalid/", {}, { events += "store:${it.id}" }, onBrowse = { events += "browse:FOOD" }) },
                marketResultsReady = state.ready, marketResultKeys = state.itemKeys(),
                marketResults = { marketHomeDiscovery(state, "https://example.invalid/", { events += "retry" },
                    { events += "browse:MARKET" }, { events += "search:MARKET" },
                    { events += "store:${it.id}" }, { events += "product:${it.id}" }) })
        }
    }

    @Test fun responsiveHomeDiscovery() {
        val width = mutableStateOf(320)
        val scale = mutableStateOf(1f)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val channel = mutableStateOf(OrderChannel.FOOD)
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, scale.value), LocalLayoutDirection provides direction.value) {
                Box(Modifier.size(width.value.dp, 850.dp).testTag("discovery-frame")) {
                    key(width.value, scale.value, direction.value, channel.value) { Home(channel.value) }
                }
            }
        }
        for (dir in LayoutDirection.entries) for (dp in listOf(320, 411, 600)) for (font in listOf(1f, 1.3f, 2f)) for (mode in listOf(OrderChannel.FOOD, OrderChannel.MARKET)) {
            rule.runOnIdle { width.value = dp; scale.value = font; direction.value = dir; channel.value = mode }
            val name = "${mode.name}-$dp-${(font * 100).toInt()}-$dir"
            val list = rule.onNodeWithTag("home-content")
            val title = if (mode == OrderChannel.FOOD) "Explore FOOD" else "Explore MARKET"
            list.performScrollToNode(hasText(title))
            rule.onNodeWithText(title).assertIsDisplayed()
            capture("$name-hero")
            if (mode == OrderChannel.FOOD) {
                list.performScrollToNode(hasText("Explore Restaurants"))
                rule.onNodeWithText("Explore Restaurants").assertIsDisplayed()
                list.performScrollToNode(hasTestTag("home-restaurant-4"))
                rule.onNodeWithTag("home-restaurant-4").assertIsDisplayed()
                capture("$name-merchant")
                list.performScrollToNode(hasText("View orders"))
                rule.onNodeWithText("View orders").assertIsDisplayed()
            } else {
                if (dp >= 411 && font == 1f) {
                    list.performScrollToNode(hasText("Vegetables"))
                    val a = rule.onNodeWithTag("market-category-art-vegetables", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                    val b = rule.onNodeWithTag("market-category-art-fish-meat", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                    assertEquals(a.top, b.top)
                }
                list.performScrollToNode(hasTestTag("market-category-shelf"))
                rule.onNodeWithTag("market-category-shelf").performScrollToNode(hasText("Beverages"))
                rule.onNodeWithText("Beverages").assertIsDisplayed()
                capture("$name-categories")
                list.performScrollToNode(hasTestTag("market-home-store-1"))
                rule.onNodeWithTag("market-home-store-1").assertIsDisplayed()
                capture("$name-merchant")
                list.performScrollToNode(hasTestTag("market-home-product-101"))
                rule.onNodeWithTag("market-home-product-101").assertIsDisplayed()
                capture("$name-product")
                list.performScrollToNode(hasText("Browse"))
                rule.onNodeWithText("Browse").assertIsDisplayed()
            }
            capture("$name-lower")
        }
    }

    @Test fun keyboardTraversesMarketDiscoveryAfterTheFixedHeader() {
        rule.setContent { Home(OrderChannel.MARKET) }
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        rule.onNodeWithContentDescription("Updates").performSemanticsAction(SemanticsActions.RequestFocus)
        for (label in listOf("Search groceries or products", "Browse local stores", "Vegetables", "Fruits", "Fish & Meat", "Dairy", "Snacks", "Beverages", "View all", "Fixture merchant 1", "Fixture merchant 2", "Fixture merchant 3", "Search products", "Fixture product 101")) {
            rule.onRoot().performKeyInput { pressKey(Key.Tab) }
            rule.onAllNodes(hasText(label) and isFocused()).assertCountEquals(1)
        }
    }

    @Test fun keyboardEntersFoodDiscoveryAfterUpdates() {
        rule.setContent { Home(OrderChannel.FOOD) }
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        rule.onNodeWithContentDescription("Updates").performSemanticsAction(SemanticsActions.RequestFocus)
        for (label in listOf("Search restaurants or dishes", "Browse restaurants")) {
            rule.onRoot().performKeyInput { pressKey(Key.Tab) }
            rule.onAllNodes(hasText(label) and isFocused()).assertCountEquals(1)
        }
    }

    @Test fun marketReadOnlyActionsAndAnchorSurviveModeAndSavedState() {
        val events = mutableListOf<String>()
        val restore = StateRestorationTester(rule)
        restore.setContent { Home(OrderChannel.MARKET, events = events) }
        val list = rule.onNodeWithTag("home-content")
        list.performScrollToNode(hasText("Browse local stores"))
        rule.onNodeWithText("Browse local stores").performClick()
        list.performScrollToNode(hasTestTag("market-category-shelf"))
        val shelf = rule.onNodeWithTag("market-category-shelf")
        for (label in listOf("Vegetables", "Fruits", "Fish & Meat", "Dairy", "Snacks", "Beverages")) {
            shelf.performScrollToNode(hasText(label))
            rule.onNodeWithText(label).performClick()
        }
        list.performScrollToNode(hasTestTag("market-home-store-1"))
        rule.onNodeWithTag("market-home-store-1").performClick()
        list.performScrollToNode(hasTestTag("market-home-product-103"))
        val item = rule.onNodeWithTag("market-home-product-103")
        val before = item.fetchSemanticsNode().boundsInRoot
        rule.onAllNodesWithText("Regular · 250 g").onFirst().assertExists()
        item.performClick()
        rule.onAllNodesWithText("Add to cart", ignoreCase = true).assertCountEquals(0)
        restore.emulateSavedInstanceStateRestore()
        assertEquals(before, item.fetchSemanticsNode().boundsInRoot)
        rule.runOnIdle { assertEquals(List(7) { "browse:MARKET" } + listOf("store:1", "product:103"), events) }
    }

    @Test fun missingStoreAndOfferRemainReadOnly() {
        val missing = market.copy(stores = null, storesError = "Fixture stores offline")
        val state = mutableStateOf(missing)
        rule.setContent { Home(OrderChannel.MARKET, state.value) }
        val list = rule.onNodeWithTag("home-content")
        list.performScrollToNode(hasText("Fixture stores offline"))
        rule.onNodeWithText("Fixture stores offline").assertIsDisplayed()
        rule.onNodeWithTag("market-home-product-101").assertDoesNotExist()
        rule.runOnIdle { state.value = market.copy(stores = marketStores.map { it.copy(reportedCurrency = null) }) }
        list.performScrollToNode(hasTestTag("market-home-product-101"))
        rule.onAllNodesWithText("Verified price or pack size unavailable").onFirst().assertIsDisplayed()
        rule.onAllNodesWithText("Add to cart", ignoreCase = true).assertCountEquals(0)
    }

    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureDiscovery") != "true") return
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "discovery-$name.png")
        rule.onNodeWithTag("discovery-frame").captureToImage().asAndroidBitmap().let { bitmap ->
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun store(id: Long, channel: OrderChannel) = Store(id, "FIXTURE-$id", "Fixture merchant $id",
        if (channel == OrderChannel.FOOD) StoreType.RESTAURANT else StoreType.GROCERY,
        if (channel == OrderChannel.FOOD) "RESTAURANT" else "GROCERY", null, null, true, true,
        BigDecimal.ZERO, BigDecimal("27.00"), BigDecimal.ZERO, 10, null, null, channel, reportedCurrency = "INR")

    private fun product(id: Long, store: Store): Product {
        val variant = ProductVariant(id + 1000, id, "Regular", "FIXTURE-$id", BigDecimal("250"), UnitType.GRAM, "GRAM",
            BigDecimal("35.00"), 8, true, true, true, null, null, "INR")
        return Product(id, "Fixture product $id", null, BigDecimal("35.00"), 8, null, null, true,
            storeId = store.id, storeName = store.name, orderChannel = store.orderChannel, defaultVariantId = variant.id,
            variants = listOf(variant), currency = "INR")
    }
}
