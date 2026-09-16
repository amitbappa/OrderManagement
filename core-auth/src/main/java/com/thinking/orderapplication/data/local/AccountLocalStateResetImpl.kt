package com.thinking.orderapplication.data.local

import com.thinking.orderapplication.domain.auth.AccountLocalStateReset
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.channel.ActiveOrderChannel
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountLocalStateResetImpl @Inject constructor(
    private val tokenStorage: TokenStorage,
    private val paymentSessionStore: PaymentSessionStore,
    private val activeOrderChannel: ActiveOrderChannel,
    private val notificationDevices: NotificationDeviceStorage,
    private val accountStateRegistry: AccountScopedStateRegistry,
) : AccountLocalStateReset {
    override suspend fun clearAccountState(preserveNotificationHandoff: Boolean) {
        accountStateRegistry.clearForAccountSwitch()
        paymentSessionStore.clear()
        activeOrderChannel.clear()
        if (!preserveNotificationHandoff) {
            notificationDevices.clearDeviceId()
            notificationDevices.clearReassignmentPermission()
        }
        // Publish SignedOut only after the remaining account-local state is clear.
        tokenStorage.clearToken()
    }
}
