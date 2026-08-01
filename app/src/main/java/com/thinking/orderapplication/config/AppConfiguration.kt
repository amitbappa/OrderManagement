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

interface AppConfiguration {
    val orderChannel: OrderChannel
    val rawOrderChannel: String
    val applicationName: String
}

data class FixedAppConfiguration(
    override val orderChannel: OrderChannel,
    override val rawOrderChannel: String = orderChannel.backendValue,
    override val applicationName: String,
) : AppConfiguration

val LegacyMarketAppConfiguration: AppConfiguration = FixedAppConfiguration(
    orderChannel = OrderChannel.MARKET,
    applicationName = "Order Application",
)
