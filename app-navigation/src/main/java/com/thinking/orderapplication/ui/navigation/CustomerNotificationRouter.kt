package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.config.OrderChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class CustomerNotificationDestination(val channel: OrderChannel, val orderId: Long)

@Singleton
class CustomerNotificationRouter @Inject constructor() {
    private val mutableDestination = MutableStateFlow<CustomerNotificationDestination?>(null)
    val destination: StateFlow<CustomerNotificationDestination?> = mutableDestination.asStateFlow()

    fun open(channel: OrderChannel, orderId: Long) {
        if (orderId > 0) mutableDestination.value = CustomerNotificationDestination(channel, orderId)
    }

    fun consume(destination: CustomerNotificationDestination) {
        mutableDestination.compareAndSet(destination, null)
    }
}
