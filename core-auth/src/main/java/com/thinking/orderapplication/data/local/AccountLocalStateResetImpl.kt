package com.thinking.orderapplication.data.local

import com.thinking.orderapplication.domain.auth.AccountLocalStateReset
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.channel.ActiveOrderChannel
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountLocalStateResetImpl @Inject constructor(
    private val tokenManager: TokenManager,
    private val paymentSessionStore: PaymentSessionStore,
    private val activeOrderChannel: ActiveOrderChannel,
    private val notificationDevices: NotificationDeviceStorage,
    private val accountStateRegistry: AccountScopedStateRegistry,
) : AccountLocalStateReset {
    override suspend fun clearAccountState(preserveNotificationHandoff: Boolean) {
        tokenManager.clearSession { clearLocalState(preserveNotificationHandoff) }
    }

    suspend fun signIn(token: String) {
        tokenManager.replaceSession(token) { clearLocalState(preserveNotificationHandoff = false) }
    }

    internal suspend fun rejectSession(session: AuthenticatedSession) {
        tokenManager.clearSession(session.id) { clearLocalState(preserveNotificationHandoff = false) }
    }

    suspend fun beginLogout(): LogoutSession? = tokenManager.withSignedInSession { id ->
        notificationDevices.allowReassignment()
        LogoutSession(id, notificationDevices.currentDeviceId())
    }

    suspend fun finishLogout(session: LogoutSession) {
        tokenManager.clearSession(session.id) { clearLocalState(preserveNotificationHandoff = true) }
    }

    private suspend fun clearLocalState(preserveNotificationHandoff: Boolean) {
        accountStateRegistry.clearForAccountSwitch()
        paymentSessionStore.clearForAccountSwitch()
        activeOrderChannel.clear()
        if (!preserveNotificationHandoff) {
            notificationDevices.clearDeviceId()
            notificationDevices.clearReassignmentPermission()
        }
    }
}

class LogoutSession internal constructor(internal val id: String, val deviceId: String?)
