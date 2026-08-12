package com.thinking.customerorder.dev

import com.thinking.orderapplication.config.OrderChannel
import org.junit.Assert.assertEquals
import org.junit.Test

class CustomerConfigurationTest {
    @Test fun `FoodNest BuildConfig uses durable application identity without fixed channel`() {
        assertEquals("com.creativemind.woodenapple", BuildConfig.APPLICATION_ID)
        assertEquals("FoodNest", BuildConfig.APPLICATION_NAME)
    }

    @Test fun `FoodNest uses final intended identity configuration and route-required channels`() {
        assertEquals("FoodNest", CustomerConfigurationModule.provideAppConfiguration().applicationName)
        assertEquals(OrderChannel.FOOD, CustomerConfigurationModule.provideScreenOrderChannelResolver().resolve("FOOD"))
        assertEquals(OrderChannel.MARKET, CustomerConfigurationModule.provideScreenOrderChannelResolver().resolve("MARKET"))
    }

    @Test fun `release sandbox is unavailable by construction`() {
        assertEquals(false, com.thinking.orderapplication.ui.payment.isSandboxPaymentFlowAvailable(false))
    }
}
