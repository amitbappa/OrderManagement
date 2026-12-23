package com.thinking.orderapplication.domain.auth

import com.thinking.orderapplication.domain.model.MarketCheckoutScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface MarketCheckoutSession {
    val pendingMarketCheckout: Flow<MarketCheckoutScope?>
    suspend fun marketCheckout(generation: SessionGeneration): MarketCheckoutScope?
    suspend fun beginMarketCheckout(generation: SessionGeneration, scope: MarketCheckoutScope): Boolean
    suspend fun bindMarketOrder(generation: SessionGeneration, scope: MarketCheckoutScope, orderId: Long)
    suspend fun clearMarketCheckout(generation: SessionGeneration, scope: MarketCheckoutScope)
}

object InactiveMarketCheckoutSession : MarketCheckoutSession {
    override val pendingMarketCheckout = flowOf(null)
    override suspend fun marketCheckout(generation: SessionGeneration) = null
    override suspend fun beginMarketCheckout(generation: SessionGeneration, scope: MarketCheckoutScope) = false
    override suspend fun bindMarketOrder(generation: SessionGeneration, scope: MarketCheckoutScope, orderId: Long) = Unit
    override suspend fun clearMarketCheckout(generation: SessionGeneration, scope: MarketCheckoutScope) = Unit
}
