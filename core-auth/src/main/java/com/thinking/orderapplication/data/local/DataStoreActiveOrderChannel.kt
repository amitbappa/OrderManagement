package com.thinking.orderapplication.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.channel.ActiveOrderChannel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.orderChannelDataStore by preferencesDataStore(name = "active_order_channel")

@Singleton
class DataStoreActiveOrderChannel internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val scope: CoroutineScope,
) : ActiveOrderChannel {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        dataStore = context.orderChannelDataStore,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    )

    private val mutationMutex = Mutex()
    private val requestedVersion = AtomicLong(0)
    private val mutableChannel = MutableStateFlow<OrderChannel?>(null)
    override val channel: StateFlow<OrderChannel?> = mutableChannel.asStateFlow()
    private val mutableRestorationComplete = MutableStateFlow(false)
    override val restorationComplete: StateFlow<Boolean> = mutableRestorationComplete.asStateFlow()

    init {
        val loadVersion = requestedVersion.get()
        scope.launch {
            mutationMutex.withLock {
                val preferences = dataStore.data
                    .catch { error ->
                        if (error is IOException) emit(emptyPreferences()) else throw error
                    }
                    .first()
                if (requestedVersion.get() == loadVersion) {
                    mutableChannel.value = preferences[ACTIVE_CHANNEL_KEY].toPersistedChannelOrNull()
                }
                mutableRestorationComplete.value = true
            }
        }
    }

    override suspend fun select(channel: OrderChannel) {
        require(channel == OrderChannel.FOOD || channel == OrderChannel.MARKET) {
            "Only FOOD or MARKET can be selected"
        }
        val requestVersion = requestedVersion.incrementAndGet()
        mutationMutex.withLock {
            if (requestVersion != requestedVersion.get()) return
            dataStore.edit { preferences -> preferences[ACTIVE_CHANNEL_KEY] = channel.name }
            mutableChannel.value = channel
        }
    }

    override suspend fun clear() {
        val requestVersion = requestedVersion.incrementAndGet()
        mutationMutex.withLock {
            if (requestVersion != requestedVersion.get()) return
            dataStore.edit { preferences -> preferences.remove(ACTIVE_CHANNEL_KEY) }
            mutableChannel.value = null
        }
    }

    internal companion object {
        val ACTIVE_CHANNEL_KEY = stringPreferencesKey("active_order_channel")
    }
}

private fun String?.toPersistedChannelOrNull(): OrderChannel? = when (this) {
    OrderChannel.FOOD.name -> OrderChannel.FOOD
    OrderChannel.MARKET.name -> OrderChannel.MARKET
    else -> null
}
