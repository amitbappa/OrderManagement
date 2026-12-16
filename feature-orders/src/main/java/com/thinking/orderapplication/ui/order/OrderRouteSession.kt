package com.thinking.orderapplication.ui.order

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The account owning one order-related back stack entry, including its saved state. */
internal class OrderRouteSession(
    scope: CoroutineScope,
    private val account: AccountSession,
    registry: AccountScopedStateRegistry,
    savedState: SavedStateHandle,
    clear: () -> Unit,
    restore: (owned: Boolean) -> Unit = {},
) {
    private val lifetime = SupervisorJob(scope.coroutineContext[Job])
    private val work = CoroutineScope(scope.coroutineContext + lifetime)
    private val cleaner = AccountScopedStateCleaner {
        lifetime.cancel()
        clear()
    }
    private val owner = work.async {
        val current = account.currentGeneration() ?: return@async null
        val saved = savedState.get<String>(SESSION_KEY)
        if (saved != null && saved != current.id) return@async null
        if (publish(current) {
                registry.register(cleaner)
                savedState[SESSION_KEY] = current.id
                restore(saved == current.id)
            }
        ) current else null
    }

    init {
        lifetime.invokeOnCompletion { registry.unregister(cleaner) }
    }

    fun launch(action: suspend (SessionGeneration) -> Unit): Job = work.launch {
        val generation = owner.await() ?: return@launch
        if (publish(generation) {}) withContext(generation) { action(generation) }
    }

    suspend fun publish(generation: SessionGeneration, update: () -> Unit): Boolean {
        val caller = currentCoroutineContext()
        caller.ensureActive()
        if (!lifetime.isActive) return false
        return account.publishIfCurrent(generation) {
            caller.ensureActive()
            if (lifetime.isActive) update()
        } && lifetime.isActive
    }

    suspend fun withCurrent(update: () -> Unit): Boolean {
        val generation = owner.await() ?: return false
        return publish(generation, update)
    }

    private companion object {
        const val SESSION_KEY = "orderRouteSessionGeneration"
    }
}
