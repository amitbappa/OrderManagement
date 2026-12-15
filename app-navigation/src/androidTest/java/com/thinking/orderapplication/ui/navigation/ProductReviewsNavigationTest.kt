package com.thinking.orderapplication.ui.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductReviewSummary
import com.thinking.orderapplication.domain.model.ProductVariant
import com.thinking.orderapplication.domain.model.UnitType
import com.thinking.orderapplication.ui.product.details.ProductDisclosureState
import com.thinking.orderapplication.ui.product.details.ProductDetailsScreen
import com.thinking.orderapplication.ui.product.details.ProductDetailsUiState
import com.thinking.orderapplication.ui.review.ReviewsSection
import com.thinking.orderapplication.ui.review.ReviewsUiState
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ProductReviewsNavigationTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun bazaarillaProductKeepsPendingAndGuardedPurchaseDisabled() {
        val regular = ProductVariant(
            id = 11, productId = 1, name = "Regular", sku = "REG", quantityValue = BigDecimal.ONE,
            unitType = UnitType.PIECE, rawUnitType = "PIECE", price = BigDecimal.TEN, stock = 5,
            isDefault = true, active = true, available = true, createdAt = null, updatedAt = null,
        )
        val unavailable = regular.copy(id = 12, name = "Unavailable portion", isDefault = false, available = false)
        val selected = mutableStateOf(regular.id)
        val verified = ProductDisclosureState.Verified(mapOf("ingredients" to "Rice"))
        val disclosures = mutableStateOf<ProductDisclosureState>(ProductDisclosureState.Loading)
        val product = Product(
            id = 1, name = "Vegetable Biryani", description = "Synthetic menu item", price = BigDecimal.TEN, stock = 5,
            createdAt = null, updatedAt = null, active = true, orderChannel = OrderChannel.FOOD,
            defaultVariantId = 11, variants = listOf(regular, unavailable),
        )
        var adds = 0
        composeRule.setContent {
            ProductDetailsScreen(
                imageBaseUrl = "", state = ProductDetailsUiState(
                    isLoading = false, product = product, selectedVariantId = selected.value, disclosures = disclosures.value,
                ),
                onBack = {}, onRetry = {}, onDecreaseQuantity = {}, onIncreaseQuantity = {}, onAddToCart = { adds++ },
                onSelectVariant = { selected.value = it }, onViewCart = {}, onOpenWishlist = {},
                wishlistContent = { _, _ -> }, reviewsContent = {}, bazaarilla = true,
                onRetryDisclosures = { disclosures.value = verified },
            )
        }
        val add = composeRule.onNodeWithText("Add to cart")
        add.performScrollTo().assertIsNotEnabled()
        composeRule.runOnIdle { disclosures.value = ProductDisclosureState.Failed }
        composeRule.onNodeWithText("Product disclosures could not be verified.").performScrollTo().assertIsDisplayed()
        add.performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Retry disclosures").performScrollTo().performClick()
        add.performScrollTo().assertIsEnabled()
        composeRule.runOnIdle { disclosures.value = ProductDisclosureState.Missing }
        composeRule.onNodeWithText("The selected variant cannot be sold.").performScrollTo().assertIsDisplayed()
        add.assertIsNotEnabled()
        composeRule.runOnIdle { disclosures.value = verified }
        composeRule.onNodeWithText("Unavailable portion", substring = true).performScrollTo().performClick()
        add.performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Regular", substring = true).performScrollTo().performClick()
        add.performScrollTo().assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(1, adds) }
    }

    @Test
    fun unavailableReviewReadsAndWritesAllowVariantSelectionAndCartNavigation() {
        val regular = ProductVariant(
            id = 11, productId = 1, name = "Regular", sku = "REG", quantityValue = BigDecimal.ONE,
            unitType = UnitType.PIECE, rawUnitType = "PIECE", price = BigDecimal.TEN, stock = 5,
            isDefault = true, active = true, available = true, createdAt = null, updatedAt = null,
        )
        val large = regular.copy(id = 12, name = "Large portion", sku = "LARGE", isDefault = false)
        val product = Product(
            id = 1, name = "Vegetable Biryani", description = null, price = BigDecimal.TEN, stock = 5,
            createdAt = null, updatedAt = null, active = true, orderChannel = OrderChannel.FOOD,
            defaultVariantId = 11, variants = listOf(regular, large),
        )
        val selected = mutableStateOf(regular.id)
        val review = mutableStateOf(
            ReviewsUiState(isLoading = false, isUnavailable = true, errorMessage = "Reviews are unavailable on this connection."),
        )
        val cartAdds = mutableListOf<Long>()
        var cartOpens = 0

        composeRule.setContent {
            MaterialTheme {
                ProductDetailsScreen(
                    imageBaseUrl = "https://example.invalid/",
                    state = ProductDetailsUiState(isLoading = false, product = product, selectedVariantId = selected.value),
                    onBack = {}, onRetry = {}, onDecreaseQuantity = {}, onIncreaseQuantity = {},
                    onAddToCart = { cartAdds += selected.value },
                    onSelectVariant = { selected.value = it },
                    onViewCart = { cartOpens++ },
                    onOpenWishlist = {},
                    wishlistContent = { _, _ -> },
                    reviewsContent = {
                        ReviewsSection(
                            state = review.value,
                            onRetry = {
                                review.value = ReviewsUiState(
                                    isLoading = false, summary = ProductReviewSummary(1, 0.0, 0, emptyList()),
                                )
                            },
                            onRefresh = {},
                            onStartCreate = {
                                review.value = review.value.copy(isEditorVisible = true, rating = 4, comment = "Review draft")
                            },
                            onStartEdit = {}, onRatingSelected = {}, onCommentChanged = {},
                            onSubmit = {
                                review.value = review.value.copy(errorMessage = "Reviews are unavailable on this connection.")
                            },
                            onCancelEditor = {}, onRequestDelete = {},
                            onDismissDelete = {}, onConfirmDelete = {},
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithText("Reviews are unavailable on this connection.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Write a review").assertDoesNotExist()
        composeRule.onNodeWithText("No reviews yet.").assertDoesNotExist()
        composeRule.onNodeWithText("Retry reviews").performScrollTo().performClick()
        composeRule.onNodeWithText("No reviews yet.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Write a review").performScrollTo().performClick()
        composeRule.onNodeWithText("Submit review").performScrollTo().performClick()
        composeRule.onNodeWithText("Reviews are unavailable on this connection.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Review draft").assertExists()
        composeRule.onNodeWithText("Review submitted.").assertDoesNotExist()

        composeRule.onNodeWithText("Vegetable Biryani").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Large portion", substring = true).performScrollTo().performClick()
        composeRule.onNodeWithText("Add to cart").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Cart").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(12L), cartAdds)
            assertEquals(1, cartOpens)
        }
    }
}
