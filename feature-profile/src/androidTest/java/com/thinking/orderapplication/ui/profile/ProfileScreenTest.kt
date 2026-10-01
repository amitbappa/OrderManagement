package com.thinking.orderapplication.ui.profile

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
        val callbacks = mutableListOf<String>()
        composeRule.setContent {
            ProfileScreen(
                state = ProfileUiState(
                    isLoading = false,
                    profile = UserProfile(
                        2,
                        "Amit",
                        "amit@example.com",
                        "9999999999",
                        "USER",
                        "2026-09-14T11:47:40.545735",
                        null,
                    ),
                ),
                onBack = {},
                onAddresses = { callbacks += "addresses" },
                onOrders = {},
                onWishlist = { callbacks += "wishlist" },
                onLogout = { callbacks += "logout" },
                onRetry = {},
                onRefresh = {},
                onEdit = { callbacks += "edit" },
                onCancel = {},
                onName = {},
                onEmail = {},
                onPhone = {},
                onSave = {},
                onDeleteAccount = { callbacks += "delete" },
                onBecomeSeller = { callbacks += "seller" },
                showTopLevelBack = false,
                showOrderHistory = false,
                customerRootStyle = true,
            )
        }

        composeRule.onNodeWithText("Back").assertDoesNotExist()
        composeRule.onNodeWithText("Order history").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Refresh profile").assertExists()
        composeRule.onNodeWithText("Member since", substring = true).assertExists()
        composeRule.onNodeWithText("User ID: 2").assertDoesNotExist()
        composeRule.onNodeWithText("Role: USER").assertDoesNotExist()
        composeRule.onNodeWithText("2026-09-14T11:47:40.545735").assertDoesNotExist()
        composeRule.onNodeWithText("Edit profile").performClick()
        composeRule.onNodeWithText("Manage addresses").assertExists()
            .performScrollTo().performClick()
        composeRule.onNodeWithText("Wishlist").performScrollTo().performClick()
        composeRule.onNodeWithText("Become a seller").performScrollTo().performClick()
        composeRule.onNodeWithText("Logout").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete account").performScrollTo().performClick()

        assertEquals(listOf("edit", "addresses", "wishlist", "seller", "logout", "delete"), callbacks)
    }
}
