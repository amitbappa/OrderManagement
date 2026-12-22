package com.thinking.orderapplication.ui.navigation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.platform.app.InstrumentationRegistry
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.ui.home.CustomerHomeRoute
import com.thinking.orderapplication.ui.home.MarketHomeCategory
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class MarketCategoryShelfTest {
    @get:Rule val rule = createComposeRule()

    private val known = listOf(
        MarketHomeCategory("vegetables", "Vegetables"),
        MarketHomeCategory("fruits", "Fruits"),
        MarketHomeCategory("fish-meat", "Fish & Meat"),
        MarketHomeCategory("dairy", "Dairy"),
        MarketHomeCategory("snacks", "Snacks"),
        MarketHomeCategory("beverages", "Beverages"),
    )
    private val catalogue = known + (7..30).map { MarketHomeCategory("fixture-$it", "Fixture $it") }
    private val shelf get() = rule.onNodeWithTag("market-category-shelf")
    private val feed get() = rule.onNodeWithTag("home-content")

    @Composable
    private fun Frame(
        width: Int = 411,
        scale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) {
        CompositionLocalProvider(LocalDensity provides Density(1f, scale), LocalLayoutDirection provides direction) {
            Box(Modifier.size(width.dp, 780.dp).testTag("market-category-frame")) { content() }
        }
    }

    @Composable
    private fun Home(
        categories: List<MarketHomeCategory>,
        owner: String? = "fixture-owner",
        channel: OrderChannel = OrderChannel.MARKET,
        browse: (OrderChannel) -> Unit = {},
    ) {
        CustomerHomeRoute(
            deliveryAddress = "Home · Synthetic Drop-off, Kolkata",
            onDeliveryAddress = {}, onBrowse = browse, onSearch = {}, cartItemCount = 0, onCart = {},
            onFoodOrderHistory = {}, previewChannel = channel, homeOwnerId = owner,
            marketCategories = categories, marketResultKeys = listOf("fixture-explore"),
            marketResults = { item(key = "fixture-explore") { Text("Explore Stores") } },
        )
    }

    @Test fun categoryCountsPreserveDiscoveryAndAllShortcutsAreReachable() {
        val count = mutableStateOf(0)
        val browsed = mutableListOf<OrderChannel>()
        rule.setContent { Frame { Home(catalogue.take(count.value), browse = { browsed += it }) } }
        shelf.assertDoesNotExist()
        rule.onNodeWithText("Browse categories").assertDoesNotExist()
        feed.performScrollToNode(hasText("Explore Stores"))
        rule.onNodeWithText("Explore Stores").assertIsDisplayed()
        capture("0")
        for (size in listOf(1, 6, 7, 12, 18, 30)) {
            rule.runOnIdle { count.value = size }
            revealShelf()
            shelf.performScrollToIndex(0)
            assertEquals(size > 6, rule.onNodeWithTag("market-category-scroll-indicator").isDisplayed())
            capture("$size-start")
            for (category in catalogue.take(size)) {
                reveal(category)
                tile(category).assertHasClickAction().assert(hasText(category.label)).assertIsDisplayed()
                val bounds = tile(category).fetchSemanticsNode().boundsInRoot
                assertTrue("Touch width for ${category.id}: $bounds", bounds.width >= 48)
                assertTrue("Touch height for ${category.id}: $bounds", bounds.height >= 48)
            }
            tile(catalogue[size - 1]).performClick()
            capture("$size-end")
        }
        rule.runOnIdle { assertEquals(List(6) { OrderChannel.MARKET }, browsed) }
        feed.performScrollToNode(hasText("Explore Stores"))
        rule.onNodeWithText("Explore Stores").assertIsDisplayed()
    }

    @Test fun nativeGeometryKeepsSixArtSlotsAndReflowsInBothDirections() {
        val width = mutableStateOf(411)
        val scale = mutableStateOf(1f)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        rule.setContent {
            Frame(width.value, scale.value, direction.value) {
                key(width.value, scale.value, direction.value) { Home(known) }
            }
        }
        for (dir in LayoutDirection.entries) for (dp in listOf(320, 411, 600)) for (font in listOf(1f, 1.3f, 2f)) {
            rule.runOnIdle { width.value = dp; scale.value = font; direction.value = dir }
            revealShelf()
            val twoRows = dp >= 411 && font == 1f || dp == 600 && font == 1.3f
            if (twoRows) {
                val first = tile(known[0]).fetchSemanticsNode().boundsInRoot
                val second = tile(known[1]).fetchSemanticsNode().boundsInRoot
                val fourth = tile(known[3]).fetchSemanticsNode().boundsInRoot
                assertEquals(first.top, second.top, 1f)
                assertEquals(first.left, fourth.left, 1f)
                assertTrue(fourth.top > first.bottom)
                assertEquals(dir == LayoutDirection.Rtl, first.left > second.left)
                val art = rule.onNodeWithTag("market-category-art-vegetables", useUnmergedTree = true)
                assertEquals(76f, art.fetchSemanticsNode().boundsInRoot.width, 1f)
            } else {
                val first = tile(known[0]).fetchSemanticsNode().boundsInRoot
                reveal(known[5])
                val last = tile(known[5]).fetchSemanticsNode().boundsInRoot
                assertEquals(first.top, last.top, 1f)
                assertTrue(shelf.position(SemanticsProperties.HorizontalScrollAxisRange) > 0f)
            }
            capture("$dp-${(font * 100).toInt()}-$dir")
        }
    }

    @Test fun longRenamedAndDuplicateLabelsKeepIdentityAndFullAccessibleText() {
        val label = "Fresh vegetables and staples from independent neighbourhood growers and suppliers ".repeat(2).trim()
        val renamed = known[0].copy(label = label)
        val fallback = MarketHomeCategory("fixture-long", label)
        val categories = listOf(known[1], renamed, renamed.copy(label = "Duplicate ID"), fallback) + known.drop(2)
        rule.setContent { Frame(320, 2f, LayoutDirection.Rtl) { Home(categories) } }
        revealShelf()
        reveal(renamed)
        tile(renamed).assert(hasText(label)).assertHasClickAction()
        rule.onNodeWithTag("market-category-art-vegetables", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("Duplicate ID").assertDoesNotExist()
        reveal(fallback)
        tile(fallback).assert(hasText(label)).assertHasClickAction()
        rule.onNodeWithTag("market-category-fallback-fixture-long", useUnmergedTree = true).assertIsDisplayed()
        capture("long-rtl-200")
    }

    @Test fun backChannelSavedStateAndAccountResetUseTheOwningRoute() {
        val owner = mutableStateOf<String?>("fixture-owner")
        val channel = mutableStateOf(OrderChannel.MARKET)
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            Frame {
                val nav = rememberNavController()
                NavHost(nav, startDestination = CustomerRoute.HOME) {
                    composable(CustomerRoute.HOME) {
                        Home(catalogue, owner.value, channel.value) { selected ->
                            nav.navigate(CustomerRoute.stores(selected)) {
                                popUpTo(CustomerRoute.HOME) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    }
                    composable(CustomerRoute.stores(OrderChannel.MARKET)) {
                        TextButton(onClick = { nav.popBackStack() }) {
                            Text("Back from MARKET Stores")
                        }
                    }
                }
            }
        }
        revealShelf()
        reveal(catalogue[18])
        val horizontal = shelf.position(SemanticsProperties.HorizontalScrollAxisRange)
        val vertical = feed.position(SemanticsProperties.VerticalScrollAxisRange)
        assertTrue(horizontal > 0f)
        tile(catalogue[18]).performClick()
        rule.onNodeWithText("Back from MARKET Stores").assertIsDisplayed().performClick()
        assertEquals(horizontal, shelf.position(SemanticsProperties.HorizontalScrollAxisRange), .01f)
        assertEquals(vertical, feed.position(SemanticsProperties.VerticalScrollAxisRange), .01f)
        rule.runOnIdle { channel.value = OrderChannel.FOOD }
        shelf.assertDoesNotExist()
        rule.runOnIdle { channel.value = OrderChannel.MARKET }
        assertEquals(horizontal, shelf.position(SemanticsProperties.HorizontalScrollAxisRange), .01f)
        restoration.emulateSavedInstanceStateRestore()
        assertEquals(horizontal, shelf.position(SemanticsProperties.HorizontalScrollAxisRange), .01f)
        rule.runOnIdle { owner.value = null }
        revealShelf()
        assertEquals(0f, shelf.position(SemanticsProperties.HorizontalScrollAxisRange), .01f)
        rule.runOnIdle { owner.value = "different-fixture-owner" }
        revealShelf()
        assertEquals(0f, shelf.position(SemanticsProperties.HorizontalScrollAxisRange), .01f)
    }

    @Test fun removedAnchorFallsBackAndGesturesScrollOnlyTheirAxis() {
        val items = mutableStateOf(catalogue)
        val callbacks = mutableListOf<OrderChannel>()
        rule.setContent { Frame { Home(items.value, browse = { callbacks += it }) } }
        revealShelf()
        val verticalStart = feed.position(SemanticsProperties.VerticalScrollAxisRange)
        shelf.performTouchInput { swipeLeft() }
        val horizontal = shelf.position(SemanticsProperties.HorizontalScrollAxisRange)
        assertTrue(horizontal > 0f)
        assertEquals(verticalStart, feed.position(SemanticsProperties.VerticalScrollAxisRange), .01f)
        shelf.performTouchInput { swipeUp() }
        assertTrue(feed.position(SemanticsProperties.VerticalScrollAxisRange) > verticalStart)
        revealShelf()
        assertEquals(horizontal, shelf.position(SemanticsProperties.HorizontalScrollAxisRange), .01f)
        rule.runOnIdle { items.value = catalogue.take(7).map { it.copy(id = "replaced-${it.id}") } }
        revealShelf()
        assertEquals(0f, shelf.position(SemanticsProperties.HorizontalScrollAxisRange), .01f)
        rule.runOnIdle { assertTrue(callbacks.isEmpty()) }
    }

    @Test fun keyboardTraversesOffscreenGroupAndReturnsInReverse() {
        rule.setContent { Frame { Home(catalogue.take(7)) } }
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        revealShelf()
        tile(known[0]).performSemanticsAction(SemanticsActions.RequestFocus)
        tile(known[0]).assertIsFocused()
        for (category in catalogue.subList(1, 7)) {
            rule.onRoot().performKeyInput { pressKey(Key.Tab) }
            tile(category).assertIsFocused()
        }
        rule.onRoot().performKeyInput {
            keyDown(Key.ShiftLeft)
            pressKey(Key.Tab)
            keyUp(Key.ShiftLeft)
        }
        tile(known[5]).assertIsFocused()
    }

    @Test fun rtlGestureAndDirectionalFocusFollowTheLeadingEdge() {
        rule.setContent { Frame(direction = LayoutDirection.Rtl) { Home(catalogue.take(12)) } }
        revealShelf()
        val vertical = feed.position(SemanticsProperties.VerticalScrollAxisRange)
        shelf.performTouchInput { swipeRight() }
        assertTrue(shelf.position(SemanticsProperties.HorizontalScrollAxisRange) > 0f)
        assertEquals(vertical, feed.position(SemanticsProperties.VerticalScrollAxisRange), .01f)
        shelf.performScrollToIndex(0)
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        tile(known[0]).performSemanticsAction(SemanticsActions.RequestFocus)
        rule.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        tile(known[1]).assertIsFocused()
        rule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        tile(known[4]).assertIsFocused()
    }

    private fun revealShelf() { feed.performScrollToNode(hasTestTag("market-category-shelf")) }

    private fun reveal(category: MarketHomeCategory) {
        shelf.performScrollToNode(hasTestTag("market-category-${category.id}"))
    }

    private fun tile(category: MarketHomeCategory) = rule.onNodeWithTag("market-category-${category.id}")

    private fun SemanticsNodeInteraction.position(
        property: SemanticsPropertyKey<ScrollAxisRange>,
    ): Float = fetchSemanticsNode().config[property].value()

    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureMarketCategories") != "true") return
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "market-categories-$name.png")
        val bitmap = rule.onNodeWithTag("market-category-frame").captureToImage().asAndroidBitmap()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
