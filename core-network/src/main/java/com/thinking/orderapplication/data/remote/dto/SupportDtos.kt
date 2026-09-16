package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class CreateSupportIssueRequestDto(val issueType: String, val orderItemId: Long?, val description: String, val requestedRefundAmount: BigDecimal?)
data class SupportRefundDto(val id: Long, val refundNumber: String, val status: String, val totalAmount: BigDecimal, val currency: String, val externalReference: String?, val requestedAt: String?, val completedAt: String?)
data class SupportIssueHistoryDto(val toStatus: String, val actorRole: String, val note: String?, val createdAt: String?)
data class SupportIssueDto(val id: Long, val caseNumber: String, val orderId: Long, val orderItemId: Long?, val itemName: String?, val issueType: String, val status: String, val customerDescription: String, val customerRequestedAmount: BigDecimal?, val currency: String, val storeResponse: String?, val resolutionNotes: String?, val createdAt: String?, val refunds: List<SupportRefundDto> = emptyList(), val history: List<SupportIssueHistoryDto> = emptyList())
data class SupportIssuePageDto(
    val content: List<SupportIssueDto> = emptyList(),
    val number: Int = 0,
    val totalPages: Int = 0,
    val last: Boolean = true,
)
