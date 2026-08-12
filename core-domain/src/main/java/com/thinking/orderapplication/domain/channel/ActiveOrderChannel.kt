package com.thinking.orderapplication.domain.channel

import com.thinking.orderapplication.config.OrderChannel
import kotlinx.coroutines.flow.StateFlow

/** Runtime vertical selection for a unified application bootstrap. */
interface ActiveOrderChannel {
    val channel: StateFlow<OrderChannel?>
    val restorationComplete: StateFlow<Boolean>

    suspend fun select(channel: OrderChannel)

    suspend fun clear()
}
