package com.thinking.orderapplication.ui.notifications

import com.thinking.orderapplication.domain.notification.NotificationType

fun NotificationType.displayTitle(): String = when (this) {
    NotificationType.CUSTOMER_ORDER_CONFIRMED -> "Order confirmed"
    NotificationType.CUSTOMER_ORDER_ACCEPTED -> "Order accepted"
    NotificationType.CUSTOMER_ORDER_PREPARING -> "Preparing"
    NotificationType.CUSTOMER_ORDER_READY -> "Ready for delivery"
    NotificationType.CUSTOMER_ORDER_SHIPPED -> "Shipped"
    NotificationType.CUSTOMER_RIDER_ASSIGNED -> "Delivery partner assigned"
    NotificationType.CUSTOMER_ORDER_PICKED_UP -> "Order picked up"
    NotificationType.CUSTOMER_ORDER_OUT_FOR_DELIVERY -> "Out for delivery"
    NotificationType.CUSTOMER_ORDER_DELIVERED -> "Delivered"
    NotificationType.CUSTOMER_ORDER_CANCELLED -> "Cancelled"
    NotificationType.CUSTOMER_ORDER_REJECTED -> "Order rejected"
    NotificationType.CUSTOMER_PAYMENT_SUCCESS -> "Payment successful"
    NotificationType.CUSTOMER_PAYMENT_FAILED -> "Payment failed"
    NotificationType.CUSTOMER_REFUND_PROCESSED -> "Refund processed"
    NotificationType.CUSTOMER_COD_DUE -> "Payment due on delivery"
    NotificationType.CUSTOMER_COD_COLLECTED -> "Paid on delivery"
    NotificationType.CUSTOMER_ISSUE_SUBMITTED -> "Support case submitted"
    NotificationType.CUSTOMER_ISSUE_UNDER_REVIEW -> "Support case under review"
    NotificationType.CUSTOMER_ISSUE_RESOLVED -> "Support case resolved"
    NotificationType.CUSTOMER_ISSUE_REJECTED -> "Support case update"
    NotificationType.CUSTOMER_PARTIAL_REFUND_INITIATED -> "Refund initiated"
    NotificationType.CUSTOMER_PARTIAL_REFUND_COMPLETED -> "Refund completed"
    NotificationType.CUSTOMER_PARTIAL_REFUND_FAILED -> "Refund update"
    NotificationType.SELLER_APPLICATION_SUBMITTED -> "Seller application submitted"
    NotificationType.SELLER_APPLICATION_UNDER_REVIEW -> "Seller application under review"
    NotificationType.SELLER_APPLICATION_APPROVED -> "Seller application approved"
    NotificationType.SELLER_APPLICATION_REJECTED -> "Seller application update"
    NotificationType.UNKNOWN -> "Bazaarilla update"
}
