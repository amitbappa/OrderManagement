package com.thinking.orderapplication.ui.cart

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.CartItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class CartScreenClearCartTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun confirmationCancelDoesNotClear() {
        var clears = 0
        var cancels = 0
        composeRule.setContent {
            MaterialTheme {
                screen(
                    state = CartUiState(
                        isLoading = false,
                        cart = cart(),
                        isClearConfirmationVisible = true,
                    ),
                    onConfirm = { clears++ },
                    onDismiss = { cancels++ },
                )
            }
        }

        composeRule.onNodeWithText("Clear cart?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(0, clears)
        assertEquals(1, cancels)
    }

    @Test
    fun confirmationClearInvokesCallback() {
        var clears = 0
        composeRule.setContent {
            MaterialTheme {
                screen(
                    state = CartUiState(
                        isLoading = false,
                        cart = cart(),
                        isClearConfirmationVisible = true,
                    ),
                    onConfirm = { clears++ },
                )
            }
        }

        composeRule.onAllNodesWithText("Clear cart", useUnmergedTree = true)[1].performClick()

        assertEquals(1, clears)
    }

    @Test
    fun clearActionIsHiddenForEmptyCart() {
        composeRule.setContent {
            MaterialTheme {
                screen(
                    state = CartUiState(
                        isLoading = false,
                        cart = Cart(null, emptyList(), BigDecimal.ZERO),
                    ),
                )
            }
        }

        composeRule.onNodeWithText("Clear cart").assertDoesNotExist()
    }

    @Composable
    private fun screen(
        state: CartUiState,
        onConfirm: () -> Unit = {},
        onDismiss: () -> Unit = {},
    ) = CartScreen(
        state = state,
        onBackToProducts = {},
        onRetry = {},
        onQuantityChange = { _, _ -> },
        onRemove = {},
        onRequestClearCart = {},
        onConfirmClearCart = onConfirm,
        onDismissClearCart = onDismiss,
        onMessageShown = {},
        onCheckout = {},
    )

    private fun cart() = Cart(
        id = 2,
        items = listOf(
            CartItem(
                id = 4,
                productId = 10,
                productName = "Keyboard",
                price = BigDecimal("20.00"),
                quantity = 2,
                total = BigDecimal("40.00"),
            ),
        ),
        totalAmount = BigDecimal("40.00"),
    )
}
