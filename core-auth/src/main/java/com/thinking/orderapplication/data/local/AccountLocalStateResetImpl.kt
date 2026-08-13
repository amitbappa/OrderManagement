package com.thinking.orderapplication.data.local

import com.thinking.orderapplication.domain.auth.AccountLocalStateReset
import com.thinking.orderapplication.domain.channel.ActiveOrderChannel
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountLocalStateResetImpl @Inject constructor(
    private val tokenStorage: TokenStorage,
    private val paymentSessionStore: PaymentSessionStore,
    private val activeOrderChannel: ActiveOrderChannel,
) : AccountLocalStateReset {
    override suspend fun clearAccountState() {
        paymentSessionStore.clear()
        activeOrderChannel.clear()
        // Publish SignedOut only after the remaining account-local state is clear.
        tokenStorage.clearToken()
    }
}
