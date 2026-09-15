package com.thinking.orderapplication.data.remote.dto

data class NotificationDto(
    val id: String,
    val type: String,
    val title: String,
    val body: String,
    val orderId: Long?,
    val orderChannel: String?,
    val read: Boolean,
    val createdAt: String,
    val aggregateType: String = "ORDER",
    val aggregateId: Long? = orderId,
)

data class NotificationPageDto(
    val content: List<NotificationDto> = emptyList(),
    val number: Int = 0,
    val totalPages: Int = 0,
    val totalElements: Long = 0,
    val last: Boolean = true,
)

data class NotificationUnreadCountDto(val unreadCount: Long)
data class NotificationReadAllDto(val markedRead: Int)
data class NotificationDeviceRequestDto(
    val token: String,
    val installationId: String,
    val platform: String = "ANDROID",
    val allowInstallationReassignment: Boolean = false,
    val reassignmentDeviceId: String? = null,
)
data class NotificationDeviceResponseDto(val id: String, val platform: String, val active: Boolean)
