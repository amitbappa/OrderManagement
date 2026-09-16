package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.local.TokenStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerNotificationRouterTest {
    @Test
    fun `typed destination remains pending for its authenticated account until consumed`() = runTest {
        val token = FakeTokenStorage("user-a-token")
        val router = CustomerNotificationRouter(token)
        val target = CustomerNavigationTarget(
            kind = CustomerNavigationTargetKind.ORDER_DETAILS,
            channel = OrderChannel.FOOD,
            orderId = 41,
        )

        assertTrue(router.open(target, CustomerNavigationOrigin.NOTIFICATIONS))
        val destination = requireNotNull(router.destination.value)
        assertEquals(target, destination.target)
        assertEquals(CustomerNavigationOrigin.NOTIFICATIONS, destination.origin)
        assertTrue(router.belongsToCurrentAccount(destination))

        router.consume(destination)
        assertNull(router.destination.value)
    }

    @Test
    fun `pending target cannot cross an account switch`() = runTest {
        val token = FakeTokenStorage("user-a-token")
        val router = CustomerNotificationRouter(token)
        router.open(CustomerNavigationTarget(CustomerNavigationTargetKind.ISSUE_DETAILS, issueId = 7))
        val userATarget = requireNotNull(router.destination.value)

        token.saveToken("user-b-token")

        assertFalse(router.belongsToCurrentAccount(userATarget))
        router.clearForAccountSwitch()
        assertNull(router.destination.value)
    }

    @Test
    fun `invalid or unauthenticated target is ignored`() = runTest {
        val token = FakeTokenStorage(null)
        val router = CustomerNotificationRouter(token)

        assertFalse(router.open(CustomerNavigationTarget(CustomerNavigationTargetKind.TRACKING, OrderChannel.MARKET, 0)))
        assertFalse(router.open(CustomerNavigationTarget(CustomerNavigationTargetKind.PROFILE)))
        assertNull(router.destination.value)
    }

    private class FakeTokenStorage(initial: String?) : TokenStorage {
        private val state = MutableStateFlow(initial)
        override val token: Flow<String?> = state
        override suspend fun currentToken(): String? = state.value
        override suspend fun saveToken(token: String) { state.value = token }
        override suspend fun clearToken() { state.value = null }
    }
}
