package com.thinking.orderapplication.domain.notification

import com.thinking.orderapplication.config.OrderChannel

enum class NotificationType {
    CUSTOMER_ORDER_CONFIRMED,
    CUSTOMER_ORDER_ACCEPTED,
    CUSTOMER_ORDER_PREPARING,
    CUSTOMER_ORDER_READY,
    CUSTOMER_ORDER_SHIPPED,
    CUSTOMER_RIDER_ASSIGNED,
    CUSTOMER_ORDER_PICKED_UP,
    CUSTOMER_ORDER_OUT_FOR_DELIVERY,
    CUSTOMER_ORDER_DELIVERED,
    CUSTOMER_ORDER_CANCELLED,
    CUSTOMER_ORDER_REJECTED,
    CUSTOMER_PAYMENT_SUCCESS,
    CUSTOMER_PAYMENT_FAILED,
    CUSTOMER_REFUND_PROCESSED,
    CUSTOMER_COD_DUE,
    CUSTOMER_COD_COLLECTED,
    CUSTOMER_ISSUE_SUBMITTED,
    CUSTOMER_ISSUE_UNDER_REVIEW,
    CUSTOMER_ISSUE_RESOLVED,
    CUSTOMER_ISSUE_REJECTED,
    CUSTOMER_PARTIAL_REFUND_INITIATED,
    CUSTOMER_PARTIAL_REFUND_COMPLETED,
    CUSTOMER_PARTIAL_REFUND_FAILED,
    SELLER_APPLICATION_SUBMITTED,
    SELLER_APPLICATION_UNDER_REVIEW,
    SELLER_APPLICATION_APPROVED,
    SELLER_APPLICATION_REJECTED,
    UNKNOWN;

    companion object {
        fun fromWire(value: String?): NotificationType = entries.firstOrNull { it.name == value } ?: UNKNOWN
    }
}

data class AppNotification(
    val id: String,
    val type: NotificationType,
    val title: String,
    val body: String,
    val orderId: Long?,
    val orderChannel: OrderChannel?,
    val read: Boolean,
    val createdAt: String,
    val aggregateType: String = "ORDER",
    val aggregateId: Long? = orderId,
)

data class NotificationPage(
    val notifications: List<AppNotification>,
    val page: Int,
    val totalPages: Int,
    val totalElements: Long,
    val last: Boolean,
)
