package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.SupportCase
import com.thinking.orderapplication.domain.model.SupportIssueType
import java.math.BigDecimal

interface SupportRepository {
    suspend fun forOrder(orderId: Long): ApiResult<List<SupportCase>>
    suspend fun create(orderId: Long, type: SupportIssueType, orderItemId: Long?, description: String, requestedAmount: BigDecimal?): ApiResult<SupportCase>
    suspend fun cancel(issueId: Long): ApiResult<SupportCase>
}
