package com.thinking.orderapplication.ui.navigation

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso.pressBack
import androidx.test.platform.app.InstrumentationRegistry
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreAvailability
import com.thinking.orderapplication.domain.model.StoreAvailabilityReason
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.ui.home.CustomerHomeRoute
import com.thinking.orderapplication.ui.home.HomeMenuActions
import com.thinking.orderapplication.ui.store.list.StoreCard
import com.thinking.orderapplication.ui.theme.BazaarillaTheme
import java.io.File
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FoodHomeV11AcceptanceTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun approvedFoodHomeUsesGuardedDestinationsAndKeepsMarketCartSeparate() {
        val actions = mutableListOf<String>()
        val preview = mutableStateOf(OrderChannel.FOOD)
        val category = mutableStateOf<String?>(null)
        val state = mutableStateOf(readyStore())
        rule.setContent {
            MaterialTheme {
                CustomerScaffold(
                    showBottomBar = true,
                    selectedDestination = CustomerBottomDestination.HOME,
                    onDestination = {},
                    cartCount = 1,
                    onCart = { actions += "cart:${preview.value.name}" },
                ) { padding ->
                    CustomerHomeRoute(
                        deliveryAddress = "Home · Synthetic Demo Drop-off",
                        onDeliveryAddress = { actions += "addresses" },
                        onBrowse = { actions += "browse:${it.name}" },
                        onSearch = { actions += "search:${it.name}" },
                        cartItemCount = 1,
                        onCart = { actions += "cart:${it.name}" },
                        modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                        previewChannel = preview.value,
                        onPreviewChannelChange = { preview.value = it },
                        onFoodOrderHistory = { actions += "orders" },
                        onUpdates = { actions += "updates" },
                        homeMenu = HomeMenuActions(
                            onProfile = { actions += "profile" },
                            onWishlist = { actions += "wishlist" },
                        ),
                        selectedFoodCategory = category.value,
                        onFoodCategory = { category.value = it },
                        foodResultsReady = state.value.resultsReady,
                        foodResults = {
                            homeDiscoveryResults(state.value, "https://example.invalid/", { actions += "retry" },
                                { actions += "restaurant:${it.id}" }, onBrowse = { actions += "browse:FOOD" })
                        },
                    )
                }
            }
        }

        val menu = rule.onNodeWithContentDescription("Open navigation menu")
        val list = rule.onNodeWithTag("home-content")
        rule.onNodeWithText("Bazaarilla").assertIsDisplayed()
        rule.onNodeWithContentDescription("Food mode").assertIsSelected()
        if (captureEnabled() && photoFile().isFile) {
            rule.waitUntil(5_000) {
                rule.onAllNodesWithContentDescription(merchantName, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
        }
        capture("food-home-default")
        menu.performClick()
        rule.onNodeWithText("Navigation").assertIsDisplayed()
        capture("food-home-menu")
        pressBack()
        rule.onNodeWithText("Navigation").assertDoesNotExist()
        rule.runOnIdle { assertEquals(emptyList<String>(), actions) }
        listOf("Profile", "Addresses", "Wishlist").forEach { destination ->
            menu.performClick()
            rule.onNode(hasText(destination) and hasAnyAncestor(isDialog())).performClick()
        }

        list.performScrollToNode(hasText("Biryani"))
        rule.onNodeWithTag("food-category-art-biryani", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("Biryani").performClick().assertIsSelected()
        list.performScrollToNode(hasText(merchantName))
        rule.onNodeWithText(merchantName).performClick()
        list.performScrollToNode(hasText("View orders"))
        capture("food-home-scrolled")
        rule.onNodeWithText("View orders").performClick()
        rule.onNodeWithContentDescription("Cart, 1 item across FOOD and MARKET").performClick()
        rule.onNodeWithContentDescription("Updates").performClick()
        rule.onNodeWithContentDescription("Market mode").performClick().assertIsSelected()
        rule.onNodeWithText("Bazaarilla").assertIsDisplayed()
        menu.assertIsDisplayed().performClick()
        rule.onNodeWithText("Navigation").assertIsDisplayed()
        capture("market-home-menu")
        rule.onNode(hasText("Wishlist") and hasAnyAncestor(isDialog())).performClick()
        rule.onNodeWithContentDescription("Updates").performClick()
        rule.onNodeWithContentDescription("Cart, 1 item across FOOD and MARKET").performClick()
        capture("market-common-home")
        rule.onNodeWithContentDescription("Food mode").performClick().assertIsSelected()
        list.performScrollToNode(hasText("Biryani"))
        rule.onNodeWithText("Biryani").assertIsSelected()
        rule.runOnIdle {
            assertEquals("Biryani", category.value)
            assertEquals(listOf("profile", "addresses", "wishlist", "restaurant:49", "orders", "cart:FOOD", "updates", "wishlist", "updates", "cart:MARKET"), actions)
        }

        rule.runOnIdle { state.value = HomeDiscoveryState(isLoading = true) }
        list.performScrollToNode(hasText("Explore Restaurants"))
        rule.onNodeWithTag("home-discovery-loading").assertIsDisplayed()
        capture("food-home-loading")
        rule.runOnIdle { state.value = HomeDiscoveryState(isLoading = false, resultsReady = true) }
        rule.onNodeWithText("No restaurants are available.").assertIsDisplayed()
        capture("food-home-empty")
        rule.runOnIdle { state.value = HomeDiscoveryState(isLoading = false, errorMessage = "The fixture catalog is unavailable") }
        rule.onNodeWithText("The fixture catalog is unavailable").assertIsDisplayed()
        capture("food-home-error")
        rule.onNodeWithText("Retry").performClick()
        rule.runOnIdle { assertEquals("retry", actions.last()) }
        rule.runOnIdle { state.value = readyStore(image = null) }
        list.performScrollToNode(hasText("No image"))
        rule.onNodeWithText("No image").assertIsDisplayed()
        capture("food-home-missing-image")
    }

    @Test
    fun foodCategorySelectionKeepsVisiblePositionAndRevealsAnOffscreenFallback() {
        val category = mutableStateOf<String?>(null)
        val longLabel = "Synthetic reference classifications and delivery selections"
        val distantCategory = "Section 8"
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            CustomerHomeRoute(
                deliveryAddress = "Home · Synthetic Demo Drop-off", onDeliveryAddress = {},
                onBrowse = {}, onSearch = {}, cartItemCount = 0, onCart = {},
                selectedFoodCategory = category.value, onFoodCategory = { category.value = it },
                foodCategoryNames = listOf(longLabel) + (1..12).map { "Section $it" },
                onFoodOrderHistory = {}, onUpdates = {}, foodResults = {
                    homeDiscoveryResults(readyStore(null), "", {}, {}, onBrowse = {})
                },
            )
        }
        val feed = rule.onNodeWithTag("home-content")
        val row = rule.onNodeWithTag("home-food-categories")
        feed.performScrollToNode(hasText("Biryani"))
        val all = rule.onNodeWithTag("home-food-all")
        val biryani = rule.onNodeWithText("Biryani")
        val horizontal = row.scrollPosition(SemanticsProperties.HorizontalScrollAxisRange)
        val vertical = feed.scrollPosition(SemanticsProperties.VerticalScrollAxisRange)
        biryani.performClick().assertIsSelected()
        assertEquals(horizontal, row.scrollPosition(SemanticsProperties.HorizontalScrollAxisRange), 0.01f)
        assertEquals(vertical, feed.scrollPosition(SemanticsProperties.VerticalScrollAxisRange), 0.01f)
        val tileHeight = all.tileHeight()

        rule.runOnIdle { category.value = distantCategory }
        rule.onNodeWithText(distantCategory).assertIsDisplayed().assertIsSelected()
        assertEquals(tileHeight, rule.onNodeWithText(distantCategory).tileHeight())
        val scrolled = row.scrollPosition(SemanticsProperties.HorizontalScrollAxisRange)
        assertTrue(
            "Reveal the selected tile without anchoring it as the first visible item",
            rule.onNodeWithText(distantCategory).getUnclippedBoundsInRoot().left > row.getUnclippedBoundsInRoot().left + 8.dp,
        )
        assertTrue(scrolled > horizontal)
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText(distantCategory).assertIsDisplayed().assertIsSelected()
        assertEquals(scrolled, row.scrollPosition(SemanticsProperties.HorizontalScrollAxisRange), 0.01f)
        rule.runOnIdle { category.value = null }
        all.assertIsDisplayed().assertIsSelected()

        row.performScrollToNode(hasText(longLabel))
        val longTile = rule.onNodeWithText(longLabel)
        assertEquals(tileHeight, longTile.tileHeight())
        longTile.performClick().assertIsSelected()
        rule.runOnIdle { assertEquals(longLabel, category.value) }
    }

    private fun SemanticsNodeInteraction.scrollPosition(
        axis: androidx.compose.ui.semantics.SemanticsPropertyKey<androidx.compose.ui.semantics.ScrollAxisRange>,
    ): Float = fetchSemanticsNode().config[axis].value()

    private fun SemanticsNodeInteraction.tileHeight() = getUnclippedBoundsInRoot().let { it.bottom - it.top }

    @Test
    fun photoLedMerchantFieldsWrapAt200PercentFontInRtl() {
        val longName = "Demo Biryani Kitchen — Synthetic Restaurant and Delivery"
        rule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(
                LocalDensity provides Density(density, 2f),
                LocalLayoutDirection provides LayoutDirection.Rtl,
            ) {
                BazaarillaTheme {
                    Box(Modifier.width(320.dp).windowInsetsPadding(WindowInsets.statusBars)) {
                        StoreCard(merchant(image = null).copy(name = longName), "https://example.invalid/", photoLed = true) {}
                    }
                }
            }
        }
        rule.onNodeWithText("No image", useUnmergedTree = true).assertIsDisplayed()
        capture("food-card-200pct-rtl")
        listOf(longName, "Restaurant", "Open", "Preparation: 0 min", "Minimum order: 0.00", "Delivery fee: 27.00")
            .forEach { value ->
                val layouts = mutableListOf<TextLayoutResult>()
                rule.onNodeWithText(value, useUnmergedTree = true).assertIsDisplayed()
                    .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                val layout = layouts.single()
                if (value == longName) assertTrue("The long merchant name wraps", layout.lineCount > 1)
                assertFalse(
                    "$value must fit without ellipsis or clipped lines",
                    (0 until layout.lineCount).any { line ->
                        layout.isLineEllipsized(line) || layout.getLineBottom(line) > layout.size.height + 1 ||
                            layout.getLineRight(line) - layout.getLineLeft(line) > layout.size.width + 2
                    },
                )
            }
    }

    private fun readyStore(image: String? = photoFile().takeIf { it.isFile }?.toURI()?.toString()) =
        HomeDiscoveryState(isLoading = false, resultsReady = true, restaurants = listOf(merchant(image)))

    private fun merchant(image: String?) = Store(
        id = 49, code = "S01-SYNTHETIC-RESTAURANT", name = merchantName,
        type = StoreType.RESTAURANT, rawType = "RESTAURANT", description = null, imageUrl = image,
        active = true, acceptingOrders = true, minimumOrderAmount = BigDecimal("0.00"),
        deliveryFee = BigDecimal("27.00"), handlingFee = BigDecimal.ZERO, estimatedPreparationMinutes = 0,
        createdAt = null, updatedAt = null, orderChannel = OrderChannel.FOOD,
        availability = StoreAvailability(
            available = true, reason = StoreAvailabilityReason.AVAILABLE, timeZone = "Asia/Kolkata",
            currentLocalDateTime = null, currentDayHours = emptyList(), closesAt = null, nextOpenAt = null,
            temporaryUnavailableUntil = null, customerMessage = "Open",
        ),
    )

    private fun photoFile() = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "s01-merchant-fixture.png")

    private fun captureEnabled() = InstrumentationRegistry.getArguments().getString("captureV11") == "true"

    private fun capture(name: String) {
        if (!captureEnabled()) return
        rule.waitForIdle()
        SystemClock.sleep(350) // Allow the Android window transition to settle before capturing the dialog.
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val directory = instrumentation.targetContext.getExternalFilesDir(null)
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private companion object {
        const val merchantName = "Demo Biryani Kitchen"
    }
}
