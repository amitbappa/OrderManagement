package com.thinking.orderapplication.ui.navigation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
class CustomerSearchPresentationTest {
    @get:Rule val compose = createComposeRule()

    private fun sample(filter: CustomerSearchFilter): CustomerSearchUiState {
        val food = filter == CustomerSearchFilter.FOOD
        val channel = if (food) OrderChannel.FOOD else OrderChannel.MARKET
        val store = Store(
            1, "TEST", if (food) "Demo Biryani Kitchen" else "Demo Grocery Counter",
            if (food) StoreType.RESTAURANT else StoreType.GROCERY, "TEST", null, null, true, true,
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 10, null, null, channel,
            reportedCurrency = "INR",
        )
        val products = (1L..12L).map { id ->
            val variant = ProductVariant(
                id, id, "Default", "sample", BigDecimal("250"), UnitType.GRAM, "GRAM",
                BigDecimal("74.00"), 1, true, true, true, null, null,
            )
            Product(
                id, if (food) "Dish $id" else "Product $id", null, BigDecimal.TEN, 1, null, null, true,
                store.id, store.name, channel, defaultVariantId = id, variants = listOf(variant),
            )
        }
        return CustomerSearchUiState(filter = filter, products = products, stores = listOf(store), isLoading = false)
    }

    @Test fun responsiveCardsAndNavigation() {
        val width = mutableStateOf(320)
        val scale = mutableStateOf(1f)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val filter = mutableStateOf(CustomerSearchFilter.ALL)
        compose.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(1f, scale.value),
                LocalLayoutDirection provides direction.value,
            ) {
                Box(Modifier.size(width.value.dp, 850.dp).testTag("frame")) {
                    CustomerScaffold(true, CustomerBottomDestination.SEARCH, {}, cartCount = 2) { padding ->
                        Box(Modifier.padding(padding)) {
                            key(width.value, scale.value, direction.value, filter.value) {
                                CustomerSearchScreen(sample(filter.value), 2, {}, {}, {}, {}, {}, {}, { _, _, _ -> }, onUpdates = {})
                            }
                        }
                    }
                }
            }
        }
        for (dir in LayoutDirection.entries) for (dp in listOf(320, 600)) {
            for (font in listOf(1f, 1.3f, 2f)) for (scope in CustomerSearchFilter.entries) {
                compose.runOnIdle {
                    width.value = dp
                    direction.value = dir
                    scale.value = font
                    filter.value = scope
                }
                val label = scope.displayName()
                val selected = compose.onNodeWithText(label).assertIsSelected().fetchSemanticsNode().boundsInRoot
                assertTrue("Filter $label at $dp, $font, $dir", selected.width >= 48 && selected.height >= 48)
                compose.onNodeWithContentDescription("Cart, 2 items across FOOD and MARKET").assertIsDisplayed()
                compose.onNodeWithText("Profile").assertIsDisplayed()
                val name = "$label-$dp-${(font * 100).toInt()}-$dir"
                capture(name)
                val start = if (font >= 1.6f) 4 else 3
                compose.onNode(hasScrollToIndexAction()).performScrollToIndex(start)
                val prefix = if (scope == CustomerSearchFilter.FOOD) "Dish" else "Product"
                val a = compose.onNodeWithText("$prefix 1").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                if (scope == CustomerSearchFilter.MARKET && dp == 600 && font < 2f) {
                    val b = compose.onNodeWithText("$prefix 2").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                    assertEquals(a.top, b.top)
                    assertEquals(dir == LayoutDirection.Rtl, a.left > b.left)
                } else {
                    assertTrue("Full width $name", a.width >= dp - 36)
                }
                if (scope == CustomerSearchFilter.MARKET) capture("$name-products")
            }
        }
    }

    @Test fun tabTraversesLazyProductsBeforeNavigation() {
        compose.setContent {
            CustomerScaffold(true, CustomerBottomDestination.SEARCH, {}, cartCount = 2) { padding ->
                Box(Modifier.padding(padding)) {
                    CustomerSearchScreen(sample(CustomerSearchFilter.MARKET), 0, {}, {}, {}, {}, {}, {}, { _, _, _ -> }, onUpdates = {})
                }
            }
        }
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        compose.onNodeWithContentDescription("Updates").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithContentDescription("Updates").assertIsFocused()
        compose.onRoot().performKeyInput { pressKey(Key.Tab) }
        compose.onNode(hasSetTextAction()).assertIsFocused()
        for (label in listOf("All", "Food", "Market")) {
            compose.onRoot().performKeyInput { pressKey(Key.Tab) }
            compose.onNodeWithText(label).assertIsFocused()
        }
        for (name in listOf("Demo Grocery Counter") + (1..12).map { "Product $it" } + "Home") {
            compose.onRoot().performKeyInput { pressKey(Key.Tab) }
            if (name == "Demo Grocery Counter") compose.onNodeWithContentDescription("Market grocery store").assertIsFocused()
            else compose.onNodeWithText(name).assertIsFocused()
        }
    }

    @Test fun anchorBeatsStaleIndexAfterCatalogReload() {
        val loaded = mutableStateOf(false)
        var saved: String? = null
        compose.setContent {
            Box(Modifier.size(320.dp, 540.dp)) {
                CustomerSearchScreen(
                    sample(CustomerSearchFilter.MARKET).copy(
                        isLoading = !loaded.value, scrollKey = "product-MARKET-6", scrollIndex = 2,
                    ),
                    0, {}, {}, {}, {}, {}, {}, { _, _, key -> saved = key },
                )
            }
        }
        compose.runOnIdle {
            assertEquals(null, saved)
            loaded.value = true
        }
        compose.onNodeWithText("Product 6").assertIsDisplayed()
        compose.runOnIdle { assertEquals("product-MARKET-6", saved) }
    }

    @Test fun retryAndEmptyFeedbackRetainTheSearchControls() {
        val error = mutableStateOf<String?>("Offline")
        compose.setContent {
            CustomerSearchScreen(
                CustomerSearchUiState(isLoading = false, errorMessage = error.value),
                0, {}, {}, {}, { error.value = null }, {}, {}, { _, _, _ -> },
            )
        }
        compose.onNodeWithText("Offline").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()
        compose.onNodeWithText("No matching stores or products.").assertIsDisplayed()
        compose.onNodeWithText("All").assertIsSelected()
    }

    private fun capture(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val image = compose.onNodeWithTag("frame").captureToImage().asAndroidBitmap()
        File(context.getExternalFilesDir(null), "search-$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
