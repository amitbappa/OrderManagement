package com.thinking.orderapplication.ui.checkout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.CartItem
import com.thinking.orderapplication.domain.model.CheckoutPreview
import com.thinking.orderapplication.domain.model.CheckoutSupplyLine
import com.thinking.orderapplication.domain.model.CheckoutSupplyTax
import com.thinking.orderapplication.domain.model.OrderPriceBreakdown
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.StoreType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class CheckoutPresentationTest {
    @get:Rule val compose = createComposeRule()
    private val item = CartItem(1, 11, "Fixture groceries", BigDecimal("100"), 1, BigDecimal("100"))
    private val address = Address(2, "Fixture Customer", "", "12 Example Lane", null, "Kolkata", "", "", "India", "HOME", true, null, null)
    private val verifiedQuote = CheckoutPreview(
        storeName = "Fixture Produce",
        storeType = StoreType.GROCERY,
        items = listOf(item),
        address = null,
        priceBreakdown = OrderPriceBreakdown(
            itemTotal = BigDecimal("100"), optionTotal = BigDecimal.ZERO, deliveryFee = BigDecimal("10"),
            handlingFee = BigDecimal("2"), tax = BigDecimal("6"), discount = BigDecimal.ZERO,
            payableAmount = BigDecimal("115"), platformFee = BigDecimal("3"),
        ),
        estimatedPreparationMinutes = null,
        availablePaymentMethods = listOf("RAZORPAY", "CASH_ON_DELIVERY"),
        quotedPaymentMethod = "RAZORPAY",
        supplyTax = CheckoutSupplyTax(
            BigDecimal("4"),
            listOf(CheckoutSupplyLine(item.productId, "INCLUSIVE", "TAXABLE", BigDecimal("4"))),
            platformFeeTax = BigDecimal.ONE,
            deliveryTax = BigDecimal.ONE,
        ),
    )
    private val ready = CheckoutUiState(
        isLoading = false, cart = Cart(7, listOf(item), item.total), preview = verifiedQuote,
        addresses = listOf(address), selectedAddressId = address.id,
    )

    @Test fun subtotalIsProvisionalUntilBackendQuoteArrives() {
        val state = mutableStateOf(ready.copy(preview = null, isPreviewLoading = true))
        show(state)
        compose.onNodeWithText("Cart subtotal: ${item.total.toPlainString()}").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Awaiting checkout quote").assertIsDisplayed()
        compose.onNodeWithText("Place order").assertIsNotEnabled()
        compose.runOnIdle { state.value = ready.copy(preview = null, previewError = "Quote failed") }
        compose.onNodeWithText("Refresh checkout").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Place order").assertIsNotEnabled()
        compose.runOnIdle { state.value = ready }
        compose.onNodeWithText("Awaiting checkout quote").assertDoesNotExist()
        compose.onNodeWithText("Total: 115 ₹").performScrollTo().assertIsDisplayed()
    }

    @Test fun retainedTaxAndFeesUseTheBackendPayable() {
        show(mutableStateOf(ready))
        listOf(
            "Total tax included in the payable: 6 ₹", "Merchandise tax: 4 ₹", "Platform fee tax: 1 ₹",
            "Delivery tax: 1 ₹", "Merchandise tax is part of total tax and is not added again.",
            "Fixture groceries · tax-inclusive price · TAXABLE · tax 4 ₹",
            "Delivery fee: 10 ₹", "Platform fee: 3 ₹", "Legacy handling fee: 2 ₹", "Total: 115 ₹",
        ).forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
    }

    @Test fun onlyCurrentAddressAndMatchingAvailableQuoteEnablePlaceOrder() {
        val state = mutableStateOf(ready)
        var submits = 0
        show(state, onPlaceOrder = { submits++ })
        listOf(
            ready.copy(addresses = emptyList(), selectedAddressId = null),
            ready.copy(addresses = emptyList()),
            ready.copy(isPreviewLoading = true),
            ready.copy(preview = null, previewError = "An item is no longer in stock."),
            ready.copy(storeUnavailable = true),
            ready.copy(selectedPaymentMethod = PaymentMethod.CASH_ON_DELIVERY),
            ready.copy(preview = verifiedQuote.copy(availablePaymentMethods = emptyList())),
        ).forEach { guarded ->
            compose.runOnIdle { state.value = guarded }
            compose.onNodeWithText("Place order").assertIsNotEnabled()
        }
        compose.runOnIdle { state.value = ready.copy(isPlacingOrder = true) }
        compose.onNodeWithText("Place order").assertDoesNotExist()
        compose.runOnIdle { state.value = ready }
        compose.onNodeWithText("Place order").performScrollTo().assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, submits) }
    }

    @Test fun selectedControlsAndPromoFocusAreAccessibleAtLargeTextInRtl() {
        show(mutableStateOf(ready), largeRtl = true)
        compose.onNodeWithText("✓ Fixture Customer: 12 Example Lane, Kolkata")
            .performScrollTo().assertIsDisplayed().assertIsSelected().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Pay Online").performScrollTo().assertIsSelected().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Place order").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        compose.onNode(hasText("Promo code") and hasSetTextAction())
            .performScrollTo().performClick().assertIsFocused()
    }

    @Test fun onlyExistingNonCodOrderOffersRecoveryAndNeverOffersPlaceOrder() {
        val state = mutableStateOf(ready.copy(existingOrderId = 30, existingPaymentMethod = PaymentMethod.RAZORPAY))
        var resumed: Long? = null
        show(state, onResumePayment = { resumed = it })
        compose.onNodeWithText("Resume payment").assertHeightIsAtLeast(48.dp).performClick()
        compose.runOnIdle {
            assertEquals(30L, resumed)
            state.value = state.value.copy(existingPaymentMethod = PaymentMethod.CASH_ON_DELIVERY)
        }
        compose.onNodeWithText("Resume payment").assertDoesNotExist()
        compose.onNodeWithText("Place order").assertDoesNotExist()
    }

    private fun show(
        state: androidx.compose.runtime.State<CheckoutUiState>,
        largeRtl: Boolean = false,
        onPlaceOrder: () -> Unit = {},
        onResumePayment: (Long) -> Unit = {},
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (largeRtl) 2f else 1f),
                LocalLayoutDirection provides if (largeRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                Box(Modifier.width(320.dp)) {
                    CheckoutScreen(
                        state = state.value, onBack = {}, onRetry = {}, onPlaceOrder = onPlaceOrder,
                        onSelectAddress = {}, onManageAddresses = {}, onDeliveryInstructionsChange = {},
                        onRefreshPreview = {}, onSelectPaymentMethod = {}, onResumePayment = onResumePayment,
                    )
                }
            }
        }
    }
}
