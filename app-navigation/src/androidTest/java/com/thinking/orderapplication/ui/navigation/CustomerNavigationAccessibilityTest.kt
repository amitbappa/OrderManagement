package com.thinking.orderapplication.ui.navigation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.thinking.orderapplication.domain.model.OrderSummary
import com.thinking.orderapplication.ui.order.history.OrderHistoryScreen
import com.thinking.orderapplication.ui.order.history.OrderHistoryUiState
import java.io.File
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class CustomerNavigationAccessibilityTest {
    @get:Rule val compose = createComposeRule()

    @Test fun responsiveOrdersLabelsAndSlotsRemainStableInBothDirections() {
        val width = mutableStateOf(360)
        val scale = mutableStateOf(1f)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val selection = mutableStateOf(CustomerBottomDestination.ORDERS)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, scale.value), LocalLayoutDirection provides direction.value) {
                MaterialTheme {
                    Box(Modifier.size(width.value.dp, 660.dp).testTag("frame")) {
                        CustomerScaffold(true, selection.value, { selection.value = it }, bazaarillaOrders = true) { padding ->
                            Column(Modifier.fillMaxSize().padding(padding).testTag("content")) {
                                Text("Order history", style = MaterialTheme.typography.headlineMedium)
                                Button(onClick = {}) { Text("Refresh") }
                                Button(onClick = {}) { Text("All") }
                                Text("FOOD-9916 · Shipped")
                                Text("MARKET-9925 · Delivered")
                            }
                        }
                    }
                }
            }
        }
        for (rtl in listOf(false, true)) {
            for (dp in listOf(360, 600)) {
                for (fontScale in listOf(1f, 1.3f, 2f)) {
                    compose.runOnIdle {
                        width.value = dp
                        scale.value = fontScale
                        direction.value = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                        selection.value = CustomerBottomDestination.ORDERS
                    }
                    val labels = listOf("Home", "Search", "Orders", "Updates", "Profile")
                    val bounds = labels.map { compose.onNodeWithText(it).fetchSemanticsNode().boundsInRoot }
                    assertEquals(if (dp == 360 && fontScale == 2f) 2 else 1, bounds.map { it.center.y }.distinct().size)
                    assertTrue(bounds.all { it.width >= 48 && it.height >= 48 })
                    assertEquals(rtl, bounds[0].left > bounds[1].left)
                    for (label in labels) {
                        val layout = mutableListOf<TextLayoutResult>()
                        compose.onNodeWithText(label, useUnmergedTree = true)
                            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layout) }
                        assertEquals(label, 1, layout.single().lineCount)
                    }
                    val contentHeight = compose.onNodeWithTag("content").fetchSemanticsNode().boundsInRoot.height
                    screenshot("orders-${dp}dp-${(fontScale * 100).toInt()}pct-${direction.value.name.lowercase()}")
                    compose.onNodeWithText("Updates").performClick()
                    compose.onNodeWithText("Updates").assertIsSelected()
                    assertEquals(contentHeight, compose.onNodeWithTag("content").fetchSemanticsNode().boundsInRoot.height)
                    assertEquals(bounds, labels.map { compose.onNodeWithText(it).fetchSemanticsNode().boundsInRoot })
                }
            }
        }
    }

    @Test fun tabVisitsTheWholeLazyContentGroupThenHandsOffToNavigation() {
        val refreshFocus = FocusRequester()
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(360.dp, 400.dp)) {
                    CustomerScaffold(true, CustomerBottomDestination.ORDERS, {}, bazaarillaOrders = true) { padding ->
                        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                            item { Button(onClick = {}, modifier = Modifier.focusRequester(refreshFocus)) { Text("Refresh") } }
                            items((1..20).toList(), key = { it }) { index ->
                                Button(onClick = {}) { Text("Order $index") }
                            }
                        }
                    }
                }
            }
        }
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        compose.runOnIdle { assertTrue("Refresh accepts keyboard focus", refreshFocus.requestFocus()) }
        compose.onNodeWithText("Refresh").assertIsFocused()
        for (index in 1..20) {
            tab()
            compose.onNodeWithText("Order $index").assertIsFocused()
        }
        tab()
        compose.onNodeWithText("Home").assertIsFocused()
    }

    @Test fun keyboardPaginationFocusesTheFirstAddedOrderBeforeNavigation() {
        fun order(id: Long) = OrderSummary(id, "ORD-$id", "CREATED", BigDecimal.TEN, null)
        val history = mutableStateOf(OrderHistoryUiState(
            orders = listOf(order(1), order(2)),
            isLoading = false,
            isLastPage = false,
            showFilters = true,
        ))
        val entryFocus = FocusRequester()
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(360.dp, 660.dp)) {
                    CustomerScaffold(true, CustomerBottomDestination.ORDERS, {}, bazaarillaOrders = true) { padding ->
                        Column(Modifier.padding(padding)) {
                            Button(onClick = {}, modifier = Modifier.focusRequester(entryFocus)) { Text("Start") }
                            OrderHistoryScreen(
                                state = history.value, onBack = {}, onOrderClick = {}, onContinueShopping = {},
                                customerRootStyle = true, showTopLevelBack = false, onRetry = {}, onRefresh = {},
                                onLoadMore = { history.value = history.value.copy(isLoadingMore = true) },
                            )
                        }
                    }
                }
            }
        }
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        compose.runOnIdle { assertTrue(entryFocus.requestFocus()) }
        tab()
        compose.onNodeWithContentDescription("Refresh orders").assertIsFocused()
        for (label in listOf("All", "Food", "Market", "ORD-1", "ORD-2", "Load more")) {
            tab()
            compose.onNodeWithText(label).assertIsFocused()
        }
        tab()
        compose.onNodeWithText("Home").assertIsFocused()
        compose.onRoot().performKeyInput {
            keyDown(Key.ShiftLeft)
            pressKey(Key.Tab)
            keyUp(Key.ShiftLeft)
        }
        compose.onNodeWithText("Load more").assertIsFocused().performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.runOnIdle {
            history.value = history.value.copy(
                orders = history.value.orders + listOf(order(3), order(4)),
                isLoadingMore = false,
                isLastPage = true,
            )
        }
        compose.onNodeWithText("ORD-3").assertIsFocused()
        tab()
        compose.onNodeWithText("ORD-4").assertIsFocused()
        tab()
        compose.onNodeWithText("Home").assertIsFocused()
    }

    @Test fun foodNavigationKeepsTheCartBadgeAndOrdersAction() {
        val cartClicks = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                CustomerScaffold(
                    true, CustomerBottomDestination.HOME, { cartClicks += it.name }, 3, { cartClicks += "CART" },
                ) { padding -> Box(Modifier.padding(padding)) { Text("FOOD Home") } }
            }
        }
        compose.onNodeWithText("Home").assertIsSelected()
        compose.onNodeWithContentDescription("Cart, 3 items across FOOD and MARKET").performClick()
        compose.onNodeWithText("Orders").performClick()
        compose.onNodeWithText("Updates").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("CART", "ORDERS"), cartClicks) }
    }

    @Test fun keyboardCartEntryRegainsFocusWhenReturningToFoodHome() {
        val inCart = mutableStateOf(false)
        val contentFocus = FocusRequester()
        compose.setContent {
            MaterialTheme {
                CustomerScaffold(
                    showBottomBar = !inCart.value,
                    selectedDestination = CustomerBottomDestination.HOME,
                    onDestination = {},
                    foodCartCount = 3,
                    onFoodCart = { inCart.value = true },
                ) { padding ->
                    Column(Modifier.padding(padding)) {
                        if (inCart.value) Button(onClick = { inCart.value = false }) { Text("Back to FOOD Home") }
                        else Button(onClick = {}, modifier = Modifier.focusRequester(contentFocus)) { Text("Browse FOOD") }
                    }
                }
            }
        }
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        compose.runOnIdle { assertTrue(contentFocus.requestFocus()) }
        tab()
        compose.onNodeWithText("Home").assertIsFocused()
        tab()
        compose.onNodeWithText("Search").assertIsFocused()
        tab()
        val cart = compose.onNodeWithContentDescription("Cart, 3 items across FOOD and MARKET")
        cart.assertIsFocused().performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNodeWithText("Back to FOOD Home").performSemanticsAction(SemanticsActions.OnClick) { it() }
        cart.assertIsFocused()
    }

    private fun tab() = compose.onRoot().performKeyInput { pressKey(Key.Tab) }

    private fun screenshot(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val image = compose.onNodeWithTag("frame").captureToImage().asAndroidBitmap()
        File(context.getExternalFilesDir(null), "$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
