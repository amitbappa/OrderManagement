package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.channel.ActiveOrderChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class ChannelSelectionCoordinatorTest {
    @Test fun `selection updates state and requests complete channel subtree reset`() = runTest {
        val active = FakeActiveOrderChannel()
        val coordinator = ChannelSelectionCoordinator(active)

        val food = coordinator.select(OrderChannel.FOOD)
        assertEquals(OrderChannel.FOOD, active.channel.value)
        assertEquals(
            ChannelSelectionResult.Selected(ChannelNavigationCommand.ResetChannelSubtree(OrderChannel.FOOD)),
            food,
        )

        val market = coordinator.select(OrderChannel.MARKET)
        assertEquals(OrderChannel.MARKET, active.channel.value)
        assertEquals(
            ChannelSelectionResult.Selected(ChannelNavigationCommand.ResetChannelSubtree(OrderChannel.MARKET)),
            market,
        )
    }

    @Test fun `checkout blocks cross-channel selection until checkout exits`() = runTest {
        val active = FakeActiveOrderChannel(OrderChannel.FOOD)
        val coordinator = ChannelSelectionCoordinator(active)

        assertSame(
            ChannelSelectionResult.CheckoutExitRequired,
            coordinator.select(OrderChannel.MARKET, checkoutActive = true),
        )
        assertEquals(OrderChannel.FOOD, active.channel.value)
    }

    @Test fun `selection coordinator has no cart side effect and clear returns Home`() = runTest {
        val active = FakeActiveOrderChannel(OrderChannel.FOOD)
        val coordinator = ChannelSelectionCoordinator(active)

        assertSame(ChannelNavigationCommand.ShowHome, coordinator.clearSelection())
        assertNull(active.channel.value)
        assertEquals(1, active.clearCalls)
    }

    @Test fun `restoration accepts agreement and refuses contradictory state`() {
        assertEquals(OrderChannel.FOOD, resolveRestoredChannel(OrderChannel.FOOD, null))
        assertEquals(OrderChannel.MARKET, resolveRestoredChannel(OrderChannel.MARKET, OrderChannel.MARKET))
        assertNull(resolveRestoredChannel(null, null))
        assertNull(resolveRestoredChannel(OrderChannel.MARKET, OrderChannel.FOOD))
        assertNull(resolveRestoredChannel(null, OrderChannel.FOOD))
        assertNull(resolveRestoredChannel(OrderChannel.UNKNOWN, null))
    }

    @Test fun `channel scoped route rejects UNKNOWN`() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            ChannelScopedRoute(ChannelScopedDestination.CART, OrderChannel.UNKNOWN)
        }
    }

    private class FakeActiveOrderChannel(initial: OrderChannel? = null) : ActiveOrderChannel {
        override val channel = MutableStateFlow(initial)
        override val restorationComplete = MutableStateFlow(true)
        var clearCalls = 0

        override suspend fun select(channel: OrderChannel) {
            this.channel.value = channel
        }

        override suspend fun clear() {
            clearCalls++
            channel.value = null
        }
    }
}
