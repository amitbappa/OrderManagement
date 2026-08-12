package com.thinking.orderapplication.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.thinking.orderapplication.config.OrderChannel
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreActiveOrderChannelTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test fun `initial selection is null and FOOD and MARKET persist`() = runTest {
        val store = dataStore(temporaryFolder.newFile("selection.preferences_pb"), this)
        val active = DataStoreActiveOrderChannel(store, backgroundScope)
        advanceUntilIdle()
        assertNull(active.channel.value)

        active.select(OrderChannel.FOOD)
        assertEquals(OrderChannel.FOOD, active.channel.value)
        assertEquals("FOOD", store.dataValue())

        active.select(OrderChannel.MARKET)
        assertEquals(OrderChannel.MARKET, active.channel.value)
        assertEquals("MARKET", store.dataValue())
    }

    @Test fun `saved selection restores after implementation recreation`() = runTest {
        val file = temporaryFolder.newFile("restoration.preferences_pb")
        val firstJob = SupervisorJob()
        val firstScope = CoroutineScope(firstJob + Dispatchers.IO)
        val firstStore = dataStore(file, firstScope)
        DataStoreActiveOrderChannel(firstStore, firstScope).select(OrderChannel.FOOD)
        assertEquals("FOOD", firstStore.dataValue())
        firstJob.cancelAndJoin()

        val restoredScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            // A new path models a fresh process while avoiding DataStore's same-JVM
            // single-instance registry for the original canonical path.
            val restoredFile = file.copyTo(temporaryFolder.newFile("restored.preferences_pb"), overwrite = true)
            val restoredStore = dataStore(restoredFile, restoredScope)
            val restored = DataStoreActiveOrderChannel(restoredStore, restoredScope)
            assertEquals(
                OrderChannel.FOOD,
                withContext(Dispatchers.IO) {
                    withTimeout(5_000) { restored.channel.filterNotNull().first() }
                },
            )
        } finally {
            restoredScope.cancel()
        }
    }

    @Test fun `unknown legacy empty and corrupt values restore as no selection`() = runTest {
        listOf("UNKNOWN", "food-old", "", "not-a-channel").forEachIndexed { index, value ->
            val store = dataStore(temporaryFolder.newFile("invalid-$index.preferences_pb"), backgroundScope)
            store.edit { it[DataStoreActiveOrderChannel.ACTIVE_CHANNEL_KEY] = value }
            val active = DataStoreActiveOrderChannel(store, backgroundScope)
            advanceUntilIdle()
            assertNull(active.channel.value)
        }
    }

    @Test fun `latest rapid selection wins and clear removes persistence`() = runTest {
        val store = dataStore(temporaryFolder.newFile("rapid.preferences_pb"), backgroundScope)
        val active = DataStoreActiveOrderChannel(store, backgroundScope)
        advanceUntilIdle()

        listOf(OrderChannel.FOOD, OrderChannel.MARKET, OrderChannel.FOOD).map { channel ->
            async { active.select(channel) }
        }.awaitAll()

        assertEquals(OrderChannel.FOOD, active.channel.value)
        assertEquals("FOOD", store.dataValue())
        active.clear()
        assertNull(active.channel.value)
        assertNull(store.dataValue())
    }

    @Test fun `UNKNOWN cannot be selected`() = runTest {
        val active = DataStoreActiveOrderChannel(
            dataStore(temporaryFolder.newFile("unknown.preferences_pb"), backgroundScope),
            backgroundScope,
        )
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking { active.select(OrderChannel.UNKNOWN) }
        }
    }

    private fun dataStore(file: File, scope: kotlinx.coroutines.CoroutineScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope) { file }

    private suspend fun DataStore<Preferences>.dataValue(): String? =
        data.first()[DataStoreActiveOrderChannel.ACTIVE_CHANNEL_KEY]
}
