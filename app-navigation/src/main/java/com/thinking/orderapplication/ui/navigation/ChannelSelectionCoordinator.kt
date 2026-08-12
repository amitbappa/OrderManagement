package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.channel.ActiveOrderChannel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Coordinates selection with navigation only; repositories remain explicit-channel. */
class ChannelSelectionCoordinator @Inject constructor(
    private val activeOrderChannel: ActiveOrderChannel,
) {
    private val mutableNavigationCommands = MutableSharedFlow<ChannelNavigationCommand>(extraBufferCapacity = 1)
    val navigationCommands: SharedFlow<ChannelNavigationCommand> = mutableNavigationCommands.asSharedFlow()

    suspend fun select(
        channel: OrderChannel,
        checkoutActive: Boolean = false,
    ): ChannelSelectionResult {
        require(channel == OrderChannel.FOOD || channel == OrderChannel.MARKET)
        if (checkoutActive && activeOrderChannel.channel.value != channel) {
            return ChannelSelectionResult.CheckoutExitRequired
        }

        activeOrderChannel.select(channel)
        val command = ChannelNavigationCommand.ResetChannelSubtree(channel)
        mutableNavigationCommands.emit(command)
        return ChannelSelectionResult.Selected(command)
    }

    suspend fun clearSelection(): ChannelNavigationCommand {
        activeOrderChannel.clear()
        return ChannelNavigationCommand.ShowHome.also { mutableNavigationCommands.emit(it) }
    }

    /** Establishes an entity's authoritative commerce channel without emitting a generic Stores route. */
    suspend fun activateForCommerce(channel: OrderChannel) {
        require(channel == OrderChannel.FOOD || channel == OrderChannel.MARKET)
        activeOrderChannel.select(channel)
    }
}

sealed interface ChannelNavigationCommand {
    data class ResetChannelSubtree(val channel: OrderChannel) : ChannelNavigationCommand
    data object ShowHome : ChannelNavigationCommand
}

sealed interface ChannelSelectionResult {
    data class Selected(val command: ChannelNavigationCommand.ResetChannelSubtree) : ChannelSelectionResult
    data object CheckoutExitRequired : ChannelSelectionResult
}

/**
 * Restoration never guesses across contradictory persisted and route state.
 * A mismatch returns null so the future unified root can safely show Home.
 */
internal fun resolveRestoredChannel(
    persistedChannel: OrderChannel?,
    routeChannel: OrderChannel?,
): OrderChannel? = when {
    routeChannel == null -> persistedChannel.validSelectionOrNull()
    routeChannel == persistedChannel -> routeChannel.validSelectionOrNull()
    else -> null
}

private fun OrderChannel?.validSelectionOrNull(): OrderChannel? =
    takeIf { it == OrderChannel.FOOD || it == OrderChannel.MARKET }

internal enum class ChannelScopedDestination {
    STORES,
    STORE_CATALOG,
    PRODUCTS,
    PRODUCT_DETAILS,
    CART,
    CHECKOUT,
    WISHLIST,
}

internal data class ChannelScopedRoute(
    val destination: ChannelScopedDestination,
    val channel: OrderChannel,
    val entityId: Long? = null,
) {
    init {
        require(channel == OrderChannel.FOOD || channel == OrderChannel.MARKET)
    }
}
