package com.thinking.customerorder.dev.notifications

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.notification.NotificationType
import java.net.URI
import java.util.UUID

data class NotificationPushPayload(
    val notificationId: UUID,
    val type: NotificationType,
    val aggregateType: String,
    val aggregateId: Long,
    val orderId: Long?,
    val orderChannel: OrderChannel?,
    val title: String,
    val body: String,
) {
    companion object {
        fun parse(data: Map<String, String>): NotificationPushPayload? {
            val id = runCatching { UUID.fromString(data["notificationId"]) }.getOrNull() ?: return null
            val type = NotificationType.fromWire(data["eventType"])
            val orderId = data["orderId"]?.toLongOrNull()?.takeIf { it > 0 }
            val channel = data["orderChannel"]?.let { raw ->
                OrderChannel.entries.firstOrNull { it.name == raw && it != OrderChannel.UNKNOWN }
            }
            val aggregateType = data["aggregateType"]?.takeIf { it == "ORDER" || it == "SELLER_APPLICATION" }
                ?: if (orderId != null) "ORDER" else return null
            val aggregateId = data["aggregateId"]?.toLongOrNull()?.takeIf { it > 0 }
                ?: orderId ?: return null
            if (aggregateType == "ORDER" && (orderId == null || channel == null)) return null
            val title = data["title"]?.trim()?.takeIf(String::isNotEmpty)?.take(120) ?: type.name
            val body = data["body"]?.trim()?.takeIf(String::isNotEmpty)?.take(500) ?: return null
            return NotificationPushPayload(id, type, aggregateType, aggregateId, orderId, channel, title, body)
        }
    }
}

object NotificationDeepLinkParser {
    fun parse(uri: String?): Pair<OrderChannel, Long>? = runCatching {
        val value = URI(uri ?: return null)
        if (value.scheme != "foodnest" || value.host != "orders") return null
        val segments = value.path.trim('/').split('/')
        if (segments.size != 2) return null
        val channel = OrderChannel.entries.firstOrNull { it.name == segments[0] && it != OrderChannel.UNKNOWN }
            ?: return null
        val orderId = segments[1].toLongOrNull()?.takeIf { it > 0 } ?: return null
        channel to orderId
    }.getOrNull()
}
