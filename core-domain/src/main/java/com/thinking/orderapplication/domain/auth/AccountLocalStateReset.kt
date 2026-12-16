package com.thinking.orderapplication.domain.auth

import java.util.concurrent.CopyOnWriteArraySet

/** Clears all account-scoped local state before the signed-out state is published. */
fun interface AccountLocalStateReset {
    suspend fun clearAccountState(preserveNotificationHandoff: Boolean)
}

suspend fun AccountLocalStateReset.clearAccountState() = clearAccountState(false)

/** Clears customer-specific state during the synchronized account teardown. */
fun interface AccountScopedStateCleaner {
    fun clearForAccountSwitch()
}

/**
 * Keeps account-state cleanup independent from Retrofit's authenticated graph. Repositories register
 * only after they are instantiated, so signing out cannot introduce a Retrofit/AuthInterceptor cycle.
 */
class AccountScopedStateRegistry {
    private val cleaners = CopyOnWriteArraySet<AccountScopedStateCleaner>()

    fun register(cleaner: AccountScopedStateCleaner) {
        cleaners += cleaner
    }

    fun unregister(cleaner: AccountScopedStateCleaner) {
        cleaners -= cleaner
    }

    fun clearForAccountSwitch() {
        cleaners.forEach(AccountScopedStateCleaner::clearForAccountSwitch)
    }
}
