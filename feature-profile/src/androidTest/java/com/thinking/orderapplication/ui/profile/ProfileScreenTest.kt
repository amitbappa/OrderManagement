package com.thinking.orderapplication.ui.profile

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.thinking.orderapplication.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ProfileScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun profileRendersAndCrossFeatureActionsUseCallbacks() {
        val callbacks = mutableListOf<String>()
        composeRule.setContent {
            ProfileScreen(
                state = ProfileUiState(
                    isLoading = false,
                    profile = UserProfile(
                        id = 2,
                        name = "Amit",
                        email = "amit@example.com",
                        phone = "9999999999",
                        role = "USER",
                        createdAt = null,
                        updatedAt = null,
                    ),
                ),
                onBack = { callbacks += "back" },
                onAddresses = { callbacks += "addresses" },
                onOrders = { callbacks += "orders" },
                onWishlist = { callbacks += "wishlist" },
                onLogout = { callbacks += "logout" },
                onRetry = {},
                onRefresh = {},
                onEdit = {},
                onCancel = {},
                onName = {},
                onEmail = {},
                onPhone = {},
                onSave = {},
                onDeleteAccount = { callbacks += "delete" },
            )
        }

        composeRule.onNodeWithText("Amit").assertExists()
        composeRule.onNodeWithText("Manage addresses").performClick()
        composeRule.onNodeWithText("Order history").performClick()
        composeRule.onNodeWithText("Wishlist").performClick()
        composeRule.onNodeWithText("Logout").performClick()
        composeRule.onNodeWithText("Delete account").performClick()

        assertEquals(listOf("addresses", "orders", "wishlist", "logout", "delete"), callbacks)
    }

    @Test
    fun permanentProfileHidesDuplicateBackAndOrdersActions() {
        composeRule.setContent {
            ProfileScreen(
                state = ProfileUiState(
                    profile = UserProfile(2, "Amit", "amit@example.com", "9999999999", "USER", null, null),
                ),
                onBack = {},
                onAddresses = {},
                onOrders = {},
                onWishlist = {},
                onLogout = {},
                onRetry = {},
                onRefresh = {},
                onEdit = {},
                onCancel = {},
                onName = {},
                onEmail = {},
                onPhone = {},
                onSave = {},
                showTopLevelBack = false,
                showOrderHistory = false,
            )
        }

        composeRule.onNodeWithText("Back").assertDoesNotExist()
        composeRule.onNodeWithText("Order history").assertDoesNotExist()
        composeRule.onNodeWithText("Manage addresses").assertExists()
        composeRule.onNodeWithText("Wishlist").assertExists()
        composeRule.onNodeWithText("Logout").assertExists()
    }
}
