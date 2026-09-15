package com.thinking.customerorder.dev.notifications

import com.thinking.orderapplication.data.local.NotificationDeviceStorage
import com.thinking.orderapplication.data.local.TokenStorage
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.notification.NotificationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationTokenRegistrar @Inject constructor(
    private val tokens: TokenStorage,
    private val devices: NotificationDeviceStorage,
    private val notifications: NotificationRepository,
) {
    suspend fun registerIfAuthenticated(fcmToken: String): Boolean {
        if (fcmToken.isBlank() || tokens.currentToken().isNullOrBlank()) return false
        val allowReassignment = devices.reassignmentAllowed()
        val reassignmentDeviceId = if (allowReassignment) devices.currentDeviceId() else null
        return when (val result = notifications.registerDevice(
            fcmToken,
            devices.installationId(),
            allowReassignment,
            reassignmentDeviceId,
        )) {
            is ApiResult.Success -> {
                devices.saveDeviceId(result.data)
                devices.clearReassignmentPermission()
                true
            }
            is ApiResult.Error -> false
        }
    }
}
