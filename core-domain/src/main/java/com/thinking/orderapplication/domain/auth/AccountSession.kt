package com.thinking.orderapplication.domain.auth

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/** Identifies the local session without exposing its bearer credential. */
data class SessionGeneration(val id: String) : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<SessionGeneration>
}

interface AccountSession {
    suspend fun currentGeneration(): SessionGeneration?

    /** Runs a short local update under the same lock as account teardown and replacement. */
    suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean
}
