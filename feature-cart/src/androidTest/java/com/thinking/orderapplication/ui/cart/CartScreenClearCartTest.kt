package com.thinking.orderapplication.ui.cart

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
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

    @Test
    fun minimumQuantityIsDisabledAndBothControlsHaveAccessibleTargets() {
        val original = cart()
        composeRule.setContent {
            screen(CartUiState(isLoading = false, cart = original.copy(items = original.items.map { it.copy(quantity = 1) })))
        }
        composeRule.onNodeWithContentDescription("Decrease quantity")
            .assertIsNotEnabled().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Increase quantity")
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Checkout").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun cartHeadingKeepsWholeWordsAtDoubleFontScaleInNarrowRtlLayout() {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f),
                LocalLayoutDirection provides LayoutDirection.Rtl,
            ) {
                Box(Modifier.width(360.dp)) {
                    screen(CartUiState(isLoading = false, cart = cart()), onBack = {})
                }
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText("Shopping cart").assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val title = layout.layoutInput.text.text
        val lines = (0 until layout.lineCount).map { line ->
            title.substring(layout.getLineStart(line), layout.getLineEnd(line, visibleEnd = true))
        }
        assertEquals(listOf("Shopping", "cart"), lines.flatMap { it.split(' ') })
        composeRule.onNodeWithText("Back").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Clear cart").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }

    @Composable
    private fun screen(
        state: CartUiState,
        onBack: (() -> Unit)? = null,
        onConfirm: () -> Unit = {},
        onDismiss: () -> Unit = {},
    ) = CartScreen(
        state = state,
        onBack = onBack,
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
