package com.thinking.orderapplication.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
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
class TokenManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : TokenStorage {
    override val token: Flow<String?> = context.authDataStore.data.map { preferences ->
        preferences[TOKEN_KEY]
    }

    override suspend fun currentToken(): String? = token.first()

    override suspend fun saveToken(token: String) {
        context.authDataStore.edit { preferences ->
            preferences[TOKEN_KEY] = token
        }
    }

    override suspend fun clearToken() {
        context.authDataStore.edit { preferences ->
            preferences.remove(TOKEN_KEY)
        }
    }

    private companion object {
        val TOKEN_KEY = stringPreferencesKey("jwt_token")
    }
}
