package com.thinking.orderapplication.domain.model

import java.math.BigDecimal

enum class SupportIssueType { MISSING_ITEM, WRONG_ITEM, DAMAGED_ITEM, QUALITY_ISSUE, QUANTITY_ISSUE, ORDER_NOT_RECEIVED, OTHER }
enum class SupportIssueStatus { OPEN, UNDER_REVIEW, AWAITING_STORE, RESOLVED, REJECTED, CANCELLED, UNKNOWN }
enum class SupportRefundStatus { REQUESTED, PROCESSING, SUCCEEDED, FAILED, CANCELLED, UNKNOWN }

data class SupportRefund(
    val id: Long, val refundNumber: String, val status: SupportRefundStatus,
    val totalAmount: BigDecimal, val currency: String, val externalReference: String?,
    val requestedAt: String?, val completedAt: String?,
)

data class SupportIssueHistory(
    val status: SupportIssueStatus,
    val actorRole: String,
    val note: String?,
    val createdAt: String?,
)

data class SupportCase(
    val id: Long, val caseNumber: String, val orderId: Long, val orderItemId: Long?,
    val itemName: String?, val issueType: SupportIssueType, val status: SupportIssueStatus,
    val description: String, val requestedAmount: BigDecimal?, val currency: String,
    val storeResponse: String?, val resolutionNotes: String?, val createdAt: String?,
    val refunds: List<SupportRefund>,
    val history: List<SupportIssueHistory> = emptyList(),
)
