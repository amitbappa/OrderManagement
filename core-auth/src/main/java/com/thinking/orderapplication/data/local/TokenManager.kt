package com.thinking.orderapplication.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authDataStore by preferencesDataStore(name = "auth")

interface TokenStorage {
    val token: Flow<String?>
    suspend fun currentToken(): String?
    suspend fun saveToken(token: String)
    suspend fun clearToken()
}

@Singleton
class TokenManager internal constructor(
    private val dataStore: DataStore<Preferences>,
) : TokenStorage {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context.authDataStore)

    override val token: Flow<String?> = dataStore.data.map { preferences ->
        preferences[TOKEN_KEY]
    }

    override suspend fun currentToken(): String? = token.first()

    override suspend fun saveToken(token: String) {
        dataStore.edit { preferences ->
            preferences[TOKEN_KEY] = token
        }
    }

    override suspend fun clearToken() {
        dataStore.edit { preferences ->
            preferences.remove(TOKEN_KEY)
        }
    }

    private companion object {
        val TOKEN_KEY = stringPreferencesKey("jwt_token")
    }
}
