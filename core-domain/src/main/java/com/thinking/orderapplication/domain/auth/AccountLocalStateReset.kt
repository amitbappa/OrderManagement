package com.thinking.orderapplication.domain.auth

/** Clears all account-scoped local state after irreversible deletion or a protected 401. */
fun interface AccountLocalStateReset {
    suspend fun clearAccountState()
}
