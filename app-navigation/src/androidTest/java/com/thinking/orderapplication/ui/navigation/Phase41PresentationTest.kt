package com.thinking.orderapplication.ui.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.ui.product.details.ProductDetailsScreen
import com.thinking.orderapplication.ui.product.details.ProductDetailsUiState
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogScreen
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogUiState
import org.junit.Before
import org.junit.After
import java.util.Locale
import androidx.compose.ui.semantics.SemanticsProperties
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class Phase41PresentationTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var originalLocale: Locale
    @Before fun useStablePresentationLocale() { originalLocale = Locale.getDefault(); Locale.setDefault(Locale.US) }
    @After fun restoreLocale() { Locale.setDefault(originalLocale) }

    @Test fun eurDetailsRetainMerchantCurrencyWhenVariantChanges() = details("EUR", "€")
    @Test fun usdDetailsRetainMerchantCurrencyWhenVariantChanges() = details("USD", "$")

    private fun details(currency: String, symbol: String) {
        val product = Product(10, "QA dish", null, BigDecimal("12.30"), 5, null, null, true,
            currency = currency, defaultVariantId = 1, variants = listOf(variant(1, "Regular", "12.30", currency), variant(2, "Large", "18.75", currency)))
        val state = mutableStateOf(ProductDetailsUiState(isLoading = false, product = product, selectedVariantId = 1))
        rule.setContent { MaterialTheme {
            ProductDetailsScreen(
                imageBaseUrl = "", state = state.value, onBack = {}, onRetry = {},
                onDecreaseQuantity = {}, onIncreaseQuantity = {}, onAddToCart = {},
                onSelectVariant = { state.value = state.value.copy(selectedVariantId = it) },
                onViewCart = {}, onOpenWishlist = {}, wishlistContent = { _, _ -> }, reviewsContent = {},
            )
        } }
        rule.onNodeWithText("Price: ${symbol}12.30").performScrollTo().assertIsDisplayed()
        // The chip is inside a horizontal LazyRow: scroll its vertical parent first.
        rule.onNodeWithText("Choose variant").performScrollTo()
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performTouchInput { swipeUp() }
        rule.onNodeWithText("Large — ${symbol}18.75").assertIsDisplayed().performClick()
        rule.runOnIdle { org.junit.Assert.assertEquals(2L, state.value.selectedVariantId) }
        rule.onNodeWithText("Price: ${symbol}18.75").performScrollTo().assertIsDisplayed()
    }

    @Test fun catalogOpenWithoutScheduleNeverSaysClosedToday() {
        catalog(StoreAvailability(true, StoreAvailabilityReason.AVAILABLE, "Asia/Kolkata", null, emptyList(), null, null, null, "Store is open"))
        rule.onNodeWithText("Open").assertIsDisplayed()
        rule.onNodeWithText("No opening hours listed for today").assertIsDisplayed()
        rule.onNodeWithText("Closed today").assertDoesNotExist()
    }
    @Test fun catalogPauseAndScheduleAreDistinct() {
        catalog(StoreAvailability(false, StoreAvailabilityReason.TEMPORARILY_UNAVAILABLE, "Asia/Kolkata", null,
            listOf(BusinessHourInterval("22:00", "02:00", true)), null, null, null, "Ordering paused"))
        rule.onNodeWithText("Ordering paused").assertIsDisplayed()
        rule.onNodeWithText("Scheduled today (Asia/Kolkata): 22:00–02:00 (next day)").assertIsDisplayed()
        rule.onNodeWithText("Open").assertDoesNotExist()
    }
    @Test fun catalogUnknownDoesNotInferOpenFromAcceptingOrders() {
        catalog(null)
        rule.onNodeWithText("Availability unknown").assertIsDisplayed()
        rule.onNodeWithText("Open").assertDoesNotExist()
    }
    private fun catalog(availability: StoreAvailability?) {
        val store = Store(1, "QA", "QA restaurant", StoreType.RESTAURANT, "RESTAURANT", null, null,
            true, true, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 10, null, null, availability = availability)
        rule.setContent { MaterialTheme {
            StoreCatalogScreen(StoreCatalogUiState(isLoading = false, store = store), "", {}, {}, {},
                onCategorySelected = {}, onRetry = {}, onLoadMore = {})
        } }
    }
    private fun variant(id: Long, name: String, price: String, currency: String) = ProductVariant(
        id, 10, name, "QA-$id", BigDecimal.ONE, UnitType.PIECE, "PIECE", BigDecimal(price), 5,
        id == 1L, true, true, null, null, currency)
}
