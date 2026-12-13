package com.thinking.orderapplication.ui.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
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
    fun unavailableReviewsAllowVariantSelectionAndCartNavigation() {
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
                            onRefresh = {}, onStartCreate = {}, onStartEdit = {}, onRatingSelected = {},
                            onCommentChanged = {}, onSubmit = {}, onCancelEditor = {}, onRequestDelete = {},
                            onDismissDelete = {}, onConfirmDelete = {},
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithText("Reviews are unavailable on this connection.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Write a review").assertDoesNotExist()
        composeRule.onNodeWithText("No reviews yet.").assertDoesNotExist()
        composeRule.onNodeWithText("Vegetable Biryani").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Large portion", substring = true).performScrollTo().performClick()
        composeRule.onNodeWithText("Add to cart").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Cart").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf(12L), cartAdds)
            assertEquals(1, cartOpens)
        }
        composeRule.onNodeWithText("Retry reviews").performScrollTo().performClick()
        composeRule.onNodeWithText("No reviews yet.").performScrollTo().assertIsDisplayed()
    }
}
