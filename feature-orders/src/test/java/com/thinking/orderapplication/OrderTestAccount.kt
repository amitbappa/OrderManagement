package com.thinking.orderapplication

import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class OrderTestAccount : AccountSession {
    val registry = AccountScopedStateRegistry()
    private var nextSession = 0
    var bearer: String? = "fixture-bearer"
        private set
    var generation: SessionGeneration? = SessionGeneration("order-test-0")
        private set

    fun replace(bearer: String? = "fixture-bearer") {
        registry.clearForAccountSwitch()
        this.bearer = bearer
        generation = bearer?.let { SessionGeneration("order-test-${++nextSession}") }
    }

    override suspend fun currentGeneration(): SessionGeneration? = generation
    override suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean {
        currentCoroutineContext().ensureActive()
        if (this.generation != generation) return false
        update()
        return true
    }
}
