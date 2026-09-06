package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.remote.dto.NotificationDto
import com.thinking.orderapplication.data.remote.dto.NotificationPageDto
import com.thinking.orderapplication.domain.notification.AppNotification
import com.thinking.orderapplication.domain.notification.NotificationPage
import com.thinking.orderapplication.domain.notification.NotificationType

fun NotificationDto.toDomain() = AppNotification(
    id = id,
    type = NotificationType.fromWire(type),
    title = title,
    body = body,
    orderId = orderId,
    orderChannel = orderChannel?.let { value -> OrderChannel.entries.firstOrNull { it.name == value } },
    aggregateType = aggregateType,
    aggregateId = aggregateId,
    read = read,
    createdAt = createdAt,
)

fun NotificationPageDto.toDomain() = NotificationPage(
    notifications = content.map(NotificationDto::toDomain),
    page = number,
    totalPages = totalPages,
    totalElements = totalElements,
    last = last,
)
