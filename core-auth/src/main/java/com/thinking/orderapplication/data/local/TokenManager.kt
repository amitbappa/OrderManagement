package com.thinking.orderapplication.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val Context.authDataStore by preferencesDataStore(name = "auth")

interface TokenStorage {
    val token: Flow<String?>
    suspend fun currentToken(): String?
}

data class HomeSession(val id: String?, val previewChannel: OrderChannel?)

internal class AuthenticatedSession(val id: String, val token: String)

@Singleton
class TokenManager internal constructor(
    private val dataStore: DataStore<Preferences>,
) : TokenStorage, AccountSession {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context.authDataStore)

    private val sessionMutex = Mutex()

    override val token: Flow<String?> = dataStore.data.map { it[TOKEN_KEY] }.distinctUntilChanged()
    override suspend fun currentToken(): String? = token.first()

    val homeSession: Flow<HomeSession> = dataStore.data.map { preferences ->
        val id = preferences.sessionId()
        HomeSession(id, if (id == null) null else preferences.homePreview())
    }.distinctUntilChanged()

    internal suspend fun currentSession(): AuthenticatedSession? = dataStore.data.first().let { preferences ->
        preferences.sessionId()?.let { id -> AuthenticatedSession(id, checkNotNull(preferences[TOKEN_KEY])) }
    }

    override suspend fun currentGeneration(): SessionGeneration? =
        withSignedInSession { SessionGeneration(it) }

    override suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean =
        withCurrentSession(generation) { update() } != null

    internal suspend fun <T> withCurrentSession(generation: SessionGeneration, action: suspend () -> T): T? =
        sessionMutex.withLock {
            if (dataStore.data.first().sessionId() != generation.id) return@withLock null
            currentCoroutineContext().ensureActive()
            action()
        }

    suspend fun saveHomePreview(sessionId: String, channel: OrderChannel, onlyIfMissing: Boolean = false) {
        require(channel == OrderChannel.FOOD || channel == OrderChannel.MARKET)
        dataStore.edit { preferences ->
            if (preferences.sessionId() == sessionId && (!onlyIfMissing || preferences.homePreview() == null)) {
                preferences[HOME_PREVIEW_KEY] = channel.name
            }
        }
    }

    internal suspend fun <T> withSignedInSession(action: suspend (String) -> T): T? =
        sessionMutex.withLock { dataStore.data.first().sessionId()?.let { action(it) } }

    internal suspend fun replaceSession(token: String, clearPrevious: suspend () -> Unit) {
        sessionMutex.withLock {
            withContext(NonCancellable) {
                if (dataStore.data.first().sessionId() != null) {
                    try {
                        clearPrevious()
                    } catch (failure: Exception) {
                        removeSession()
                        throw failure
                    }
                }
                dataStore.edit { preferences ->
                    preferences[TOKEN_KEY] = token
                    preferences[SESSION_ID_KEY] = UUID.randomUUID().toString()
                    preferences.remove(HOME_PREVIEW_KEY)
                }
            }
        }
    }

    internal suspend fun clearSession(expectedId: String? = null, clearAccount: suspend () -> Unit) {
        sessionMutex.withLock {
            if (expectedId != null && dataStore.data.first().sessionId() != expectedId) return@withLock
            withContext(NonCancellable) {
                try {
                    clearAccount()
                } finally {
                    // Keep SignedIn published until the account-local cleanup is finished.
                    removeSession()
                }
            }
        }
    }

    private suspend fun removeSession() {
        dataStore.edit { preferences ->
            preferences.remove(TOKEN_KEY)
            preferences.remove(SESSION_ID_KEY)
            preferences.remove(HOME_PREVIEW_KEY)
        }
    }

    private fun Preferences.sessionId(): String? =
        if (this[TOKEN_KEY].isNullOrBlank()) null else this[SESSION_ID_KEY] ?: "legacy"

    private fun Preferences.homePreview(): OrderChannel? = when (this[HOME_PREVIEW_KEY]) {
        OrderChannel.FOOD.name -> OrderChannel.FOOD
        OrderChannel.MARKET.name -> OrderChannel.MARKET
        else -> null
    }

    private companion object {
        val TOKEN_KEY = stringPreferencesKey("jwt_token")
        val SESSION_ID_KEY = stringPreferencesKey("session_generation")
        val HOME_PREVIEW_KEY = stringPreferencesKey("home_preview_channel")
    }
}
