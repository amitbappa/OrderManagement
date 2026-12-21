package com.thinking.orderapplication.ui.navigation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.UserProfile
import com.thinking.orderapplication.domain.notification.AppNotification
import com.thinking.orderapplication.domain.notification.NotificationType
import com.thinking.orderapplication.ui.home.CustomerHomeRoute
import com.thinking.orderapplication.ui.home.HomeMenuActions
import com.thinking.orderapplication.ui.notifications.NotificationInboxScreen
import com.thinking.orderapplication.ui.notifications.NotificationInboxUiState
import com.thinking.orderapplication.ui.profile.ProfileScreen
import com.thinking.orderapplication.ui.profile.ProfileUiState
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class NavigationConsistencyTest {
    @get:Rule val rule = createComposeRule()

    @Test fun commonHomeMastheadMenuAndNavigationReflow() {
        val width = mutableStateOf(320)
        val scale = mutableStateOf(1f)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val mode = mutableStateOf(OrderChannel.FOOD)
        val events = mutableListOf<String>()
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, scale.value), LocalLayoutDirection provides direction.value) {
                Box(Modifier.size(width.value.dp, 850.dp).testTag("review-frame")) {
                    CustomerScaffold(true, CustomerBottomDestination.HOME, {}, cartCount = 123,
                        onCart = { events += "cart:${mode.value}" }) { padding ->
                        key(width.value, scale.value, direction.value, mode.value) {
                            CustomerHomeRoute(
                                "Home · Synthetic Navigation Review Drop-off, Kolkata", { events += "addresses" }, {}, {}, 123, {},
                                modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                                previewChannel = mode.value, onPreviewChannelChange = { mode.value = it },
                                onFoodOrderHistory = {}, onUpdates = { events += "updates" },
                                homeMenu = HomeMenuActions({ events += "profile" }, { events += "wishlist" }),
                            )
                        }
                    }
                }
            }
        }
        for (dir in LayoutDirection.entries) for (dp in listOf(320, 411, 600)) for (font in listOf(1f, 1.3f, 2f)) {
            for (channel in listOf(OrderChannel.FOOD, OrderChannel.MARKET)) {
                rule.runOnIdle { width.value = dp; scale.value = font; direction.value = dir; mode.value = channel }
                val name = "${channel.name}-$dp-${(font * 100).toInt()}-$dir"
                val menu = rule.onNodeWithContentDescription("Open navigation menu")
                val bell = rule.onNodeWithContentDescription("Updates")
                val address = rule.onNodeWithContentDescription("Delivery address")
                listOf(menu, bell, address).forEach { target -> assertTarget(target, name) }
                assertTrue(name, !bell.fetchSemanticsNode().boundsInRoot.overlaps(address.fetchSemanticsNode().boundsInRoot))
                rule.onNodeWithContentDescription(if (channel == OrderChannel.FOOD) "Food mode" else "Market mode").assertIsSelected()
                listOf("Home", "Search", "Cart", "Orders", "Profile").forEach { assertTarget(rule.onNodeWithText(it), name) }
                rule.onNodeWithText("Home").assertIsSelected()
                capture("navigation-$name")
                bell.performClick()
                rule.onNodeWithContentDescription("Cart, 123 items across FOOD and MARKET").performClick()
                menu.performClick()
                rule.onNodeWithText("Navigation").assertIsDisplayed()
                val close = rule.onNodeWithContentDescription("Close menu")
                assertTarget(close, name)
                listOf("Profile", "Addresses", "Wishlist").forEach {
                    rule.onNode(hasText(it) and hasAnyAncestor(isDialog())).assertHasClickAction()
                }
                close.performClick()
                menu.performClick()
                rule.onNode(hasText("Wishlist") and hasAnyAncestor(isDialog())).performClick()
                rule.runOnIdle { assertEquals(listOf("updates", "cart:$channel", "wishlist"), events.takeLast(3)) }
            }
        }
    }

    @Test fun profileAndUpdatesResponsiveWithPreservedActions() {
        val width = mutableStateOf(320)
        val scale = mutableStateOf(1f)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val updates = mutableStateOf(false)
        val events = mutableListOf<String>()
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, scale.value), LocalLayoutDirection provides direction.value) {
                Box(Modifier.size(width.value.dp, 850.dp).testTag("review-frame")) {
                    CustomerScaffold(true, CustomerBottomDestination.PROFILE, {}, cartCount = 3) { padding ->
                        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
                            key(width.value, scale.value, direction.value, updates.value) {
                                if (updates.value) NotificationInboxScreen(
                                    state = NotificationInboxUiState(notifications = listOf(AppNotification(
                                        "review-update", NotificationType.UNKNOWN, "Synthetic update", "Controlled synthetic update", null, null, false, "2026-12-20T12:00:00Z",
                                    )), loading = false, unreadCount = 1),
                                    onNotification = { events += "notification" }, onReadAll = { events += "read-all" },
                                    onRetry = {}, onLoadMore = {}, onBack = { updates.value = false },
                                ) else ProfileScreen(
                                    ProfileUiState(isLoading = false, profile = UserProfile(1, "Synthetic Customer", "acceptance@example.test", "0000000000", "CUSTOMER", "2026-01-15", null)),
                                    onBack = {}, onAddresses = { events += "addresses" }, onOrders = {},
                                    onWishlist = { events += "wishlist" }, onLogout = { events += "logout" }, onRetry = {},
                                    onRefresh = { events += "refresh" }, onEdit = { events += "edit" }, onCancel = {},
                                    onName = {}, onEmail = {}, onPhone = {}, onSave = {}, onDeleteAccount = { events += "delete" },
                                    onBecomeSeller = { events += "seller" }, showTopLevelBack = false,
                                    showOrderHistory = false, customerRootStyle = true, onUpdates = { updates.value = true },
                                )
                            }
                        }
                    }
                }
            }
        }
        for (dir in LayoutDirection.entries) for (dp in listOf(320, 411, 600)) for (font in listOf(1f, 1.3f, 2f)) {
            rule.runOnIdle { width.value = dp; scale.value = font; direction.value = dir; updates.value = false }
            val name = "$dp-${(font * 100).toInt()}-$dir"
            assertTarget(rule.onNodeWithContentDescription("Refresh profile"), name)
            assertTarget(rule.onNodeWithContentDescription("Updates"), name)
            capture("profile-$name")
            rule.onNodeWithText("Addresses").performScrollTo().performClick()
            rule.onNodeWithText("Delete account").performScrollTo().performClick()
            rule.onNodeWithContentDescription("Updates").performClick()
            assertTarget(rule.onNodeWithText("Back"), name)
            assertTarget(rule.onNodeWithText("Mark all read"), name)
            capture("updates-$name")
            rule.onNodeWithText("Mark all read").performClick()
            rule.onNodeWithText("Bazaarilla update").performScrollTo().performClick()
            rule.onNodeWithText("Back").performClick()
            rule.runOnIdle { assertEquals(listOf("addresses", "delete", "read-all", "notification"), events.takeLast(4)) }
        }
    }

    private fun assertTarget(node: SemanticsNodeInteraction, name: String) {
        node.assertIsDisplayed()
        val bounds = node.fetchSemanticsNode().boundsInRoot
        assertTrue("$name: $bounds", bounds.width >= 48f && bounds.height >= 48f)
    }

    private fun capture(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val image = rule.onNodeWithTag("review-frame").captureToImage().asAndroidBitmap()
        File(context.getExternalFilesDir(null), "$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
