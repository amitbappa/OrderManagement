package com.thinking.orderapplication.domain.auth

/** Identifies the local session without exposing its bearer credential. */
data class SessionGeneration(val id: String)

interface AccountSession {
    suspend fun currentGeneration(): SessionGeneration?

    /** Runs a short local update under the same lock as account teardown and replacement. */
    suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean
}
