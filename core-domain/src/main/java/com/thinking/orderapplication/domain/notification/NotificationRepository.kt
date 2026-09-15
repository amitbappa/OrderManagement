package com.thinking.orderapplication.domain.notification

import com.thinking.orderapplication.domain.common.ApiResult

interface NotificationRepository {
    suspend fun list(page: Int = 0, size: Int = 20): ApiResult<NotificationPage>
    suspend fun unreadCount(): ApiResult<Long>
    suspend fun markRead(id: String): ApiResult<AppNotification>
    suspend fun markAllRead(): ApiResult<Int>
    suspend fun registerDevice(
        token: String,
        installationId: String,
        allowReassignment: Boolean = false,
        reassignmentDeviceId: String? = null,
    ): ApiResult<String>
    suspend fun deactivateDevice(deviceId: String): ApiResult<Unit>
}
