package com.thinking.orderapplication.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TokenManagerTest {
    @get:Rule val temporaryFolder = TemporaryFolder()
    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var manager: TokenManager

    @Before fun setUp() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        dataStore = PreferenceDataStoreFactory.create(scope = scope) {
            temporaryFolder.newFile("auth.preferences_pb")
        }
        manager = TokenManager(dataStore)
    }

    @After fun tearDown() { scope.cancel() }

    @Test fun `save makes token available through current value and flow`() = runTest {
        manager.saveToken("abc123")
        assertEquals("abc123", manager.currentToken())
        assertEquals("abc123", manager.token.first())
    }

    @Test fun `clear removes only authentication token`() = runTest {
        val unrelatedKey = stringPreferencesKey("unrelated_preference")
        dataStore.edit { it[unrelatedKey] = "preserve-me" }
        manager.saveToken("abc123")
        manager.clearToken()
        assertNull(manager.currentToken())
        assertNull(manager.token.first())
        assertEquals("preserve-me", dataStore.data.first()[unrelatedKey])
    }
}
