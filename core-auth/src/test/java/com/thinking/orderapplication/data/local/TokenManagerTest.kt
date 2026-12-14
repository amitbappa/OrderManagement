package com.thinking.orderapplication.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thinking.orderapplication.config.OrderChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TokenManagerTest {
    @get:Rule val temporaryFolder = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val previewKey = stringPreferencesKey("home_preview_channel")
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var manager: TokenManager

    @Before fun setUp() {
        dataStore = PreferenceDataStoreFactory.create(scope = scope) { temporaryFolder.root.resolve("auth.preferences_pb") }
        manager = TokenManager(dataStore)
    }

    @After fun tearDown() { scope.cancel() }

    @Test fun `save makes token available through current value and flow`() = runBlocking {
        manager.replaceSession("fixture-bearer") {}
        assertEquals("fixture-bearer", manager.currentToken())
        assertEquals("fixture-bearer", manager.token.first())
    }

    @Test fun `clear removes credentials and preview and leaves unrelated preferences`() = runBlocking {
        val unrelatedKey = stringPreferencesKey("unrelated_preference")
        dataStore.edit { it[unrelatedKey] = "preserve-me" }
        manager.replaceSession("fixture-bearer") {}
        manager.saveHomePreview(checkNotNull(manager.homeSession.first().id), OrderChannel.FOOD)
        manager.clearSession {}
        assertNull(manager.currentToken())
        assertEquals(HomeSession(null, null), manager.homeSession.first())
        assertNull(dataStore.data.first()[previewKey])
        assertEquals("preserve-me", dataStore.data.first()[unrelatedKey])
    }

    @Test fun `FOOD and MARKET preferences restore independently of the persisted shopping channel`() = runBlocking {
        val commerceStore = PreferenceDataStoreFactory.create(scope = scope) {
            temporaryFolder.root.resolve("active_order_channel.preferences_pb")
        }
        val commerce = DataStoreActiveOrderChannel(commerceStore, scope)
        commerce.restorationComplete.first { it }
        manager.replaceSession("fixture-bearer") {}
        val id = checkNotNull(manager.homeSession.first().id)

        commerce.select(OrderChannel.MARKET)
        manager.saveHomePreview(id, OrderChannel.FOOD)
        assertEquals(HomeSession(id, OrderChannel.FOOD), TokenManager(dataStore).homeSession.first())
        assertEquals(OrderChannel.MARKET, commerce.channel.value)

        commerce.select(OrderChannel.FOOD)
        manager.saveHomePreview(id, OrderChannel.MARKET)
        assertEquals(HomeSession(id, OrderChannel.MARKET), TokenManager(dataStore).homeSession.first())
        assertEquals(OrderChannel.FOOD, commerce.channel.value)
    }

    @Test fun `legacy session with missing or invalid preview can seed the fallback once`() = runBlocking {
        dataStore.edit { it[stringPreferencesKey("jwt_token")] = "legacy-fixture-bearer" }
        val id = checkNotNull(manager.homeSession.first().id)
        assertEquals(HomeSession(id, null), manager.homeSession.first())

        for (value in listOf("UNKNOWN", "invalid", "")) {
            dataStore.edit { it[previewKey] = value }
            assertEquals(HomeSession(id, null), manager.homeSession.first())
        }
        manager.saveHomePreview(id, OrderChannel.MARKET, onlyIfMissing = true)
        manager.saveHomePreview(id, OrderChannel.FOOD, onlyIfMissing = true)
        assertEquals(HomeSession(id, OrderChannel.MARKET), manager.homeSession.first())
        manager.saveHomePreview(id, OrderChannel.FOOD)
        assertEquals(HomeSession(id, OrderChannel.FOOD), manager.homeSession.first())
    }

    @Test fun `signed out storage cannot restore or write an orphaned preview`() = runBlocking {
        dataStore.edit { it[previewKey] = "MARKET" }
        assertEquals(HomeSession(null, null), manager.homeSession.first())
        manager.saveHomePreview("legacy", OrderChannel.FOOD)
        assertEquals("MARKET", dataStore.data.first()[previewKey])
        manager.replaceSession("fixture-bearer") {}
        assertNull(manager.homeSession.first().previewChannel)
    }
}
