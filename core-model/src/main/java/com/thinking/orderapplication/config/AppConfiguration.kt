package com.thinking.orderapplication.config

enum class OrderChannel {
    FOOD,
    MARKET,
    UNKNOWN;

    val backendValue: String
        get() = name

    companion object {
        fun fromBackendValue(value: String?): OrderChannel =
            entries.firstOrNull { it != UNKNOWN && it.name == value } ?: UNKNOWN
    }
}

interface OrderChannelProvider {
    val orderChannel: OrderChannel
}

interface AppConfiguration {
    val applicationName: String
    val marketBasketEnabled: Boolean get() = false
    val marketBasketSandbox: Boolean get() = false
}

data class FixedAppConfiguration(
    override val applicationName: String,
    override val marketBasketEnabled: Boolean = false,
    override val marketBasketSandbox: Boolean = false,
) : AppConfiguration

data class FixedOrderChannelProvider(
    override val orderChannel: OrderChannel,
) : OrderChannelProvider {
    init {
        require(orderChannel == OrderChannel.FOOD || orderChannel == OrderChannel.MARKET)
    }
}

val LegacyMarketAppConfiguration: AppConfiguration = FixedAppConfiguration(
    applicationName = "Order Application",
)

val LegacyMarketOrderChannelProvider: OrderChannelProvider =
    FixedOrderChannelProvider(OrderChannel.MARKET)
