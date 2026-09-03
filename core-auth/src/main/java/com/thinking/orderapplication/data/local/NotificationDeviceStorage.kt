package com.thinking.orderapplication.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.notificationDataStore by preferencesDataStore(name = "notification_device")

interface NotificationDeviceStorage {
    suspend fun installationId(): String
    suspend fun currentDeviceId(): String?
    suspend fun saveDeviceId(deviceId: String)
    suspend fun clearDeviceId()
    suspend fun reassignmentAllowed(): Boolean
    suspend fun allowReassignment()
    suspend fun clearReassignmentPermission()
}

@Singleton
class DataStoreNotificationDeviceStorage internal constructor(
    private val dataStore: DataStore<Preferences>,
) : NotificationDeviceStorage {
    @Inject constructor(@ApplicationContext context: Context) : this(context.notificationDataStore)

    override suspend fun installationId(): String {
        dataStore.data.first()[INSTALLATION_ID]?.let { return it }
        val generated = UUID.randomUUID().toString()
        dataStore.edit { preferences ->
            if (preferences[INSTALLATION_ID] == null) preferences[INSTALLATION_ID] = generated
        }
        return dataStore.data.first()[INSTALLATION_ID] ?: generated
    }

    override suspend fun currentDeviceId(): String? = dataStore.data.first()[DEVICE_ID]
    override suspend fun saveDeviceId(deviceId: String) {
        dataStore.edit { it[DEVICE_ID] = deviceId }
    }
    override suspend fun clearDeviceId() {
        dataStore.edit { it.remove(DEVICE_ID) }
    }
    override suspend fun reassignmentAllowed(): Boolean = dataStore.data.first()[REASSIGNMENT_ALLOWED] == true
    override suspend fun allowReassignment() {
        dataStore.edit { it[REASSIGNMENT_ALLOWED] = true }
    }
    override suspend fun clearReassignmentPermission() {
        dataStore.edit { it.remove(REASSIGNMENT_ALLOWED) }
    }

    private companion object {
        val INSTALLATION_ID = stringPreferencesKey("installation_id")
        val DEVICE_ID = stringPreferencesKey("server_device_id")
        val REASSIGNMENT_ALLOWED = booleanPreferencesKey("reassignment_allowed_after_logout")
    }
}
