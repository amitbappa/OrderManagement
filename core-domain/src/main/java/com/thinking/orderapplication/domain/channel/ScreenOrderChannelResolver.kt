package com.thinking.orderapplication.domain.channel

import com.thinking.orderapplication.config.OrderChannel

const val ORDER_CHANNEL_ROUTE_ARGUMENT = "orderChannel"

interface ScreenOrderChannelResolver {
    fun resolve(routeValue: String?): OrderChannel
}

class FixedScreenOrderChannelResolver(
    private val fixedChannel: OrderChannel,
) : ScreenOrderChannelResolver {
    init { require(fixedChannel == OrderChannel.FOOD || fixedChannel == OrderChannel.MARKET) }

    override fun resolve(routeValue: String?): OrderChannel {
        val routeChannel = routeValue.toRouteOrderChannelOrNull()
        require(routeChannel == null || routeChannel == fixedChannel) { "Route channel does not match fixed application" }
        return fixedChannel
    }
}

val LegacyMarketScreenOrderChannelResolver: ScreenOrderChannelResolver =
    FixedScreenOrderChannelResolver(OrderChannel.MARKET)

object RouteScreenOrderChannelResolver : ScreenOrderChannelResolver {
    override fun resolve(routeValue: String?): OrderChannel =
        requireNotNull(routeValue.toRouteOrderChannelOrNull()) { "A valid route channel is required" }
}

fun String?.toRouteOrderChannelOrNull(): OrderChannel? = when (this) {
    OrderChannel.FOOD.name -> OrderChannel.FOOD
    OrderChannel.MARKET.name -> OrderChannel.MARKET
    else -> null
}
