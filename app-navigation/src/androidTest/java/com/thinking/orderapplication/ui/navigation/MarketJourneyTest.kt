package com.thinking.orderapplication.ui.navigation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import com.thinking.orderapplication.ui.home.CustomerHomeRoute
import com.thinking.orderapplication.ui.store.catalog.*
import com.thinking.orderapplication.ui.store.list.*
import com.thinking.orderapplication.ui.product.details.*
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.catalogPrice
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.test.platform.app.InstrumentationRegistry
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductVariant
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.model.UnitType
import java.io.File
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class MarketJourneyTest {
    @get:Rule val compose = createComposeRule()

    private val store = Store(
        1, "TEST", "Demo Grocery Counter",
        StoreType.GROCERY, "TEST", null, null, true, true,
        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 10, null, null, OrderChannel.MARKET,
        reportedCurrency = "INR",
    )
    private val products = (1L..12L).map { id ->
        val variant = ProductVariant(
            id, id, "Default", "sample", BigDecimal("250"), UnitType.GRAM, "GRAM",
            BigDecimal("74.00"), 1, true, true, true, null, null,
        )
        Product(
            id, "Product $id", null, BigDecimal.TEN, 1, null, null, true,
            store.id, store.name, OrderChannel.MARKET, defaultVariantId = id, variants = listOf(variant),
        )
    }

    private val catalog = StoreCatalogUiState(
        isLoading = false, store = store, products = products, isLastPage = false,
        categories = listOf(Category(11, 1, store.name, "Cereal", null, null, 0, true, null, null, OrderChannel.MARKET)),
        disclosures = mapOf("legalName" to "Demo seller", "foodRegistration" to "Synthetic"),
    )

    @Test fun responsiveMarketJourney() {
        val width = mutableStateOf(320)
        val scale = mutableStateOf(1f)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val scene = mutableStateOf("Home")
        compose.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(1f, scale.value),
                LocalLayoutDirection provides direction.value,
            ) {
                Box(Modifier.size(width.value.dp, 850.dp).testTag("frame")) {
                    CustomerScaffold(true, CustomerBottomDestination.HOME, {}, cartCount = 2) { padding ->
                        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
                            key(width.value, scale.value, direction.value, scene.value) {
                                MarketScene(scene.value, 2)
                            }
                        }
                    }
                }
            }
        }
        for (dir in LayoutDirection.entries) for (dp in listOf(320, 600)) {
            for (font in listOf(1f, 1.3f, 2f)) for (page in listOf("Home", "Stores", "Catalog", "Details")) {
                compose.runOnIdle {
                    width.value = dp
                    direction.value = dir
                    scale.value = font
                    scene.value = page
                }
                val name = "$page-$dp-${(font * 100).toInt()}-$dir"
                compose.onNodeWithContentDescription("Cart, 2 items across FOOD and MARKET").assertIsDisplayed()
                compose.onNodeWithContentDescription("Updates").assertExists()
                compose.onNodeWithText("Profile").assertIsDisplayed()
                capture(name)
                when (page) {
                    "Home" -> {
                        compose.onNodeWithContentDescription("Market mode").assertIsSelected()
                        compose.onNodeWithTag("home-content").performScrollToNode(hasText("Browse"))
                        compose.onNodeWithText("Browse").assertIsDisplayed()
                        capture("$name-lower")
                    }
                    "Catalog" -> {
                        compose.onNodeWithTag("market-grid").performScrollToIndex(if (font >= 1.6f) 3 else 2)
                        val first = compose.onNodeWithText("Product 1").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                        if (dp == 600 && font < 2f) {
                            val second = compose.onNodeWithText("Product 2").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                            assertEquals(first.top, second.top)
                            assertEquals(dir == LayoutDirection.Rtl, first.left > second.left)
                        } else assertTrue(name, first.width >= dp - 36)
                        if (dir == LayoutDirection.Rtl) {
                            val results = mutableListOf<TextLayoutResult>()
                            compose.onAllNodesWithText("250 g", useUnmergedTree = true)[0]
                                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
                            assertEquals(ResolvedTextDirection.Ltr, results.single().getParagraphDirection(0))
                        }
                        capture("$name-grid")
                    }
                    "Details" -> {
                        compose.onNodeWithText("Add to cart").performScrollTo().assertIsDisplayed()
                        capture("$name-buy")
                    }
                    else -> compose.onNodeWithText(store.name).assertIsDisplayed()
                }
            }
        }
    }

    @Composable
    private fun MarketScene(scene: String, count: Int) {
        when (scene) {
            "Home" -> CustomerHomeRoute(
                "Home · Synthetic Demo Drop-off, Kolkata", {}, {}, {}, count, {},
                initialChannel = OrderChannel.MARKET, onFoodOrderHistory = {}, onUpdates = {},
            )
            "Stores" -> StoreListScreen(
                StoreListUiState(false, listOf(store)), "", {}, {}, {}, {}, {}, {},
                count, showLegacyAccountActions = false, bazaarilla = true, market = true, onUpdates = {},
            )
            "Catalog" -> StoreCatalogScreen(catalog, "", {}, {}, {}, count, {}, {}, {},
                bazaarilla = true, market = true, onUpdates = {})
            else -> ProductDetailsScreen(
                "", ProductDetailsUiState(false, products.first().copy(
                        currency = "INR", variants = listOf(products.first().variants.single().copy(currency = "INR")),
                    ),
                    selectedVariantId = 1,
                    disclosures = ProductDisclosureState.Verified(mapOf("quantity" to "250", "unit" to "GRAM")),
                ), {}, {}, {}, {}, {}, {}, {}, {}, count, { _, _ -> }, {},
                bazaarilla = true, market = true, onUpdates = {},
            )
        }
    }

    @Test fun cartBadgeCountsAndReflow() {
        val count = mutableStateOf(0)
        val width = mutableStateOf(320)
        val scale = mutableStateOf(1f)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val scene = mutableStateOf("Home")
        compose.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(1f, scale.value),
                LocalLayoutDirection provides direction.value,
            ) {
                Box(Modifier.size(width.value.dp, 850.dp).testTag("frame")) {
                    CustomerScaffold(true, CustomerBottomDestination.HOME, {}, cartCount = count.value) { padding ->
                        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
                            key(width.value, scale.value, direction.value, scene.value) {
                                MarketScene(scene.value, count.value)
                            }
                        }
                    }
                }
            }
        }
        for (n in listOf(0, 1, 9, 12, 99, 123)) for (dir in LayoutDirection.entries) {
            for (dp in listOf(320, 600)) for (font in listOf(1f, 1.3f, 2f)) {
                for (page in listOf("Home", "Stores", "Catalog", "Details")) {
                    compose.runOnIdle {
                        count.value = n
                        width.value = dp
                        direction.value = dir
                        scale.value = font
                        scene.value = page
                    }
                    val name = "badge-$n-$page-$dp-${(font * 100).toInt()}-$dir"
                    val description = when (n) {
                        1 -> "Cart, 1 item across FOOD and MARKET"
                        else -> "Cart, $n items across FOOD and MARKET"
                    }
                    val cart = compose.onNodeWithContentDescription(description).assertIsDisplayed().assertHasClickAction()
                    val badge = compose.onNodeWithTag("cart-badge", useUnmergedTree = true)
                    if (n == 0) {
                        badge.assertDoesNotExist()
                    } else {
                        val bounds = badge.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                        val action = cart.fetchSemanticsNode().boundsInRoot
                        assertTrue(name, bounds.left >= action.left && bounds.right <= action.right &&
                            bounds.top >= action.top && bounds.bottom <= action.bottom)
                        val layouts = mutableListOf<TextLayoutResult>()
                        badge.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                        val layout = layouts.single()
                        assertEquals(if (n > 99) "99+" else n.toString(), layout.layoutInput.text.text)
                        val visible = if (n > 99) "99+" else n.toString()
                        assertEquals(name, 1, layout.lineCount)
                        assertEquals(name, ResolvedTextDirection.Ltr, layout.getParagraphDirection(0))
                        assertEquals(name, visible.length, layout.getLineEnd(0, visibleEnd = true))
                        // TextLayoutResult's paragraph can span its maximum constraint.
                        // Check the actual glyph line and the rendered node dimensions.
                        val lineWidth = layout.getLineRight(0) - layout.getLineLeft(0)
                        val lineHeight = layout.getLineBottom(0) - layout.getLineTop(0)
                        assertTrue("$name: glyph line ${lineWidth}x$lineHeight in $bounds",
                            lineWidth <= bounds.width + 1 && lineHeight <= bounds.height + 1)
                        assertTrue(name, bounds.width >= layout.size.width && bounds.height >= layout.size.height)
                        File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
                            "market-$name.txt").writeText(
                            "$description | $visible | action=$action | text=$bounds | glyph=${lineWidth}x$lineHeight")
                        capture("$name-cart", cart)
                    }
                    compose.onNodeWithContentDescription("Updates").assertExists()
                    compose.onNodeWithText("Profile").assertIsDisplayed()
                    capture(name)
                }
            }
        }
    }

    @Test fun keyboardCategoryProductAndPageActions() {
        val events = mutableListOf<String>()
        compose.setContent {
            StoreCatalogScreen(catalog, "", {}, { events += "item $it" }, {}, 0,
                { events += "filter $it" }, {}, { events += "more" }, bazaarilla = true, market = true)
        }
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        compose.onNodeWithContentDescription("Cart").performSemanticsAction(SemanticsActions.RequestFocus)
        for (label in listOf("All", "Cereal", "Product 1", "Product 2")) {
            compose.onRoot().performKeyInput { pressKey(Key.Tab) }
            compose.onNodeWithText(label).assertIsFocused()
        }
        compose.onRoot().performKeyInput { pressKey(Key.Enter) }
        compose.onNodeWithTag("market-grid").performScrollToIndex(0)
        compose.onNodeWithText("Cereal").performClick()
        compose.onNodeWithTag("market-grid").performScrollToNode(hasText("Load more"))
        compose.onNodeWithText("Load more").performClick()
        compose.runOnIdle { assertEquals(listOf("item 2", "filter 11", "more"), events) }
    }

    @Test fun catalogRestoresScrollAndVerifiedOffer() {
        val state = mutableStateOf(catalog)
        compose.setContent {
            StoreCatalogScreen(state.value, "", {}, {}, {}, 0, {}, {}, {}, bazaarilla = true, market = true,
                onScroll = { _, scroll -> state.value = state.value.copy(scroll = scroll) })
        }
        val price = BigDecimal("74.00").catalogPrice("INR")
        compose.onAllNodesWithText("Price: $price")[0].assertExists()
        val grid = compose.onNodeWithTag("market-grid")
        fun restoreAfterHydration(product: String, atBottom: Boolean) {
            val before = compose.onNodeWithText(product).fetchSemanticsNode().boundsInRoot
            val saved = compose.runOnIdle { state.value }
            assertEquals(atBottom, saved.scroll.bottom != null)
            compose.runOnIdle { state.value = StoreCatalogUiState() }
            grid.assertIsDisplayed()
            compose.runOnIdle { state.value = saved }
            assertEquals(before, compose.onNodeWithText(product).fetchSemanticsNode().boundsInRoot)
        }

        grid.performScrollToNode(hasText("Product 8"))
        restoreAfterHydration("Product 8", atBottom = false)
        grid.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10_000f) }
        restoreAfterHydration("Product 12", atBottom = true)
    }

    @Test fun catalogCartBackKeepsInteriorAndBottomViewport() {
        val state = mutableStateOf(catalog.copy(selectedCategoryId = 11, currentPage = 1, isLastPage = true))
        compose.setContent {
            val nav = rememberNavController()
            val entry by nav.currentBackStackEntryAsState()
            CustomerScaffold(
                showBottomBar = entry?.destination?.route != "cart",
                selectedDestination = CustomerBottomDestination.HOME,
                onDestination = {},
                cartCount = 2,
                onCart = { nav.navigate("cart") },
            ) { padding ->
                NavHost(nav, "catalog", Modifier.padding(padding)) {
                    composable("catalog") {
                        StoreCatalogScreen(
                            state.value, "", {}, {}, {}, 2, {}, {}, {},
                            bazaarilla = true, market = true, onUpdates = {},
                            modifier = Modifier.consumeWindowInsets(padding),
                            onScroll = { _, scroll -> state.value = state.value.copy(scroll = scroll) },
                        )
                    }
                    composable("cart") {
                        Button(onClick = { nav.popBackStack() }) { Text("Cart Back") }
                    }
                }
            }
        }

        val grid = compose.onNodeWithTag("market-grid")
        fun roundTrip(product: String, atBottom: Boolean) {
            val before = compose.onNodeWithText(product).fetchSemanticsNode().boundsInRoot
            val saved = compose.runOnIdle { state.value.scroll }
            assertEquals(atBottom, saved.bottom != null)
            assertTrue(saved.offset > 0 || atBottom)
            compose.onNodeWithContentDescription("Cart, 2 items across FOOD and MARKET").performClick()
            compose.onNodeWithText("Cart Back").performClick()
            assertEquals(before, compose.onNodeWithText(product).fetchSemanticsNode().boundsInRoot)
            compose.runOnIdle {
                assertEquals(saved, state.value.scroll)
                assertEquals(11L, state.value.selectedCategoryId)
                assertEquals(1, state.value.currentPage)
                assertEquals(products, state.value.products)
            }
        }

        grid.performScrollToNode(hasText("Product 8"))
        grid.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 50f) }
        roundTrip("Product 8", atBottom = false)

        grid.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10_000f) }
        roundTrip("Product 12", atBottom = true)
    }

    @Test fun shortcutsOnlyBrowseAndModeRestores() {
        val events = mutableListOf<OrderChannel>()
        val restore = StateRestorationTester(compose)
        restore.setContent {
            CustomerHomeRoute("Demo", {}, { events += it }, {}, 0, {}, initialChannel = OrderChannel.MARKET,
                onFoodOrderHistory = {})
        }
        compose.onNodeWithText("Vegetables").performClick()
        val list = compose.onNodeWithTag("home-content")
        list.performScrollToNode(hasText("Browse"))
        compose.onNodeWithText("Browse").performClick()
        compose.onNodeWithContentDescription("Food mode").performClick()
        compose.onNodeWithContentDescription("Market mode").performClick()
        restore.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Browse").assertIsDisplayed()
        assertEquals(listOf(OrderChannel.MARKET, OrderChannel.MARKET), events)
    }

    @Test fun variantChoiceAndDisclosureGate() {
        val first = products.first().variants.single()
        val other = first.copy(id = 42, name = "Larger pack", isDefault = false)
        val item = products.first().copy(variants = listOf(first, other))
        var chosen = 0L
        compose.setContent {
            ProductDetailsScreen(
                "", ProductDetailsUiState(false, item, selectedVariantId = first.id, disclosures = ProductDisclosureState.Missing),
                {}, {}, {}, {}, {}, { chosen = it }, {}, {}, 0, { _, _ -> }, {},
                bazaarilla = true, market = true,
            )
        }
        compose.onNodeWithText(other.selectionLabel).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(42L, chosen) }
        compose.onNodeWithText("Add to cart").performScrollTo().assertIsNotEnabled()
        captureRoot("unavailable")
    }

    @Test fun catalogFeedbackAndRetry() {
        var retries = 0
        val state = mutableStateOf(StoreCatalogUiState())
        compose.setContent {
            StoreCatalogScreen(state.value, "", {}, {}, {}, 0, {}, { retries++ }, {},
                bazaarilla = true, market = true)
        }
        captureRoot("loading")
        compose.runOnIdle { state.value = catalog.copy(products = emptyList()) }
        compose.onNodeWithText("No products are available in this category.").assertIsDisplayed()
        captureRoot("empty")
        compose.runOnIdle { state.value = StoreCatalogUiState(isLoading = false, errorMessage = "Offline") }
        compose.onNodeWithText("Offline").assertIsDisplayed()
        captureRoot("error")
        compose.onNodeWithText("Retry").performClick()
        compose.runOnIdle { assertEquals(1, retries) }
    }

    private fun captureRoot(name: String) = capture(name, compose.onRoot())

    private fun capture(name: String, node: SemanticsNodeInteraction = compose.onNodeWithTag("frame")) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val image = node.captureToImage().asAndroidBitmap()
        File(context.getExternalFilesDir(null), "market-$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
