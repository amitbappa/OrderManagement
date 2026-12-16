package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.SupportApi
import com.thinking.orderapplication.data.remote.dto.*
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.auth.SessionGeneration
import kotlinx.coroutines.CancellationException
import kotlin.coroutines.coroutineContext
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.repository.SupportRepository
import java.io.IOException
import java.math.BigDecimal
import javax.inject.Inject

class SupportRepositoryImpl @Inject constructor(private val api: SupportApi, private val gson: Gson) : SupportRepository {
    override suspend fun forOrder(orderId: Long) = execute({ api.forOrder(orderId, coroutineContext[SessionGeneration]) }) { it.map(SupportIssueDto::domain) }
    override suspend fun get(issueId: Long) = execute({ api.get(issueId, coroutineContext[SessionGeneration]) }) { it.domain() }
    override suspend fun mine(page: Int, size: Int) = execute({ api.mine(page, size, generation = coroutineContext[SessionGeneration]) }) { response ->
        response.content.map(SupportIssueDto::domain)
    }
    override suspend fun create(orderId: Long, type: SupportIssueType, orderItemId: Long?, description: String, requestedAmount: BigDecimal?) = execute({
        api.create(orderId, CreateSupportIssueRequestDto(type.name, orderItemId, description.trim(), requestedAmount), coroutineContext[SessionGeneration])
    }) { it.domain() }
    override suspend fun cancel(issueId: Long) = execute({ api.cancel(issueId, coroutineContext[SessionGeneration]) }) { it.domain() }

    private suspend fun <D : Any, R> execute(call: suspend () -> retrofit2.Response<D>, map: (D) -> R): ApiResult<R> = try {
        val response = call(); val body = response.body()
        when {
            response.isSuccessful && body != null -> ApiResult.Success(map(body))
            response.isSuccessful -> ApiResult.Error("The server returned an empty response.", response.code())
            else -> ApiResult.Error(backendMessage(response.errorBody()?.string()) ?: defaultMessage(response.code()), response.code())
        }
    } catch (cancelled: CancellationException) { throw cancelled
    } catch (_: IOException) { ApiResult.Error("Unable to reach the server. Check your connection and try again.")
    } catch (_: Exception) { ApiResult.Error("Something went wrong. Please try again.") }

    private fun backendMessage(raw: String?) = raw?.let { runCatching { gson.fromJson(it, ErrorResponseDto::class.java).message }.getOrNull() }?.takeIf(String::isNotBlank)
    private fun defaultMessage(code: Int) = when (code) {
        400 -> "Check the issue details and requested amount."
        401, 403 -> "Your session has expired. Please log in again."
        404 -> "This order or support case is not available."
        409 -> "An active issue already exists or this case has changed."
        else -> "The support request could not be completed."
    }
}

private fun SupportIssueDto.domain() = SupportCase(
    id, caseNumber, orderId, orderItemId, itemName,
    enumValues<SupportIssueType>().firstOrNull { it.name == issueType } ?: SupportIssueType.OTHER,
    enumValues<SupportIssueStatus>().firstOrNull { it.name == status } ?: SupportIssueStatus.UNKNOWN,
    customerDescription, customerRequestedAmount, currency, storeResponse, resolutionNotes, createdAt,
    refunds.map { refund -> SupportRefund(refund.id, refund.refundNumber,
        enumValues<SupportRefundStatus>().firstOrNull { it.name == refund.status } ?: SupportRefundStatus.UNKNOWN,
        refund.totalAmount, refund.currency, refund.externalReference, refund.requestedAt, refund.completedAt) },
    history.map { entry -> SupportIssueHistory(
        enumValues<SupportIssueStatus>().firstOrNull { it.name == entry.toStatus } ?: SupportIssueStatus.UNKNOWN,
        entry.actorRole, entry.note, entry.createdAt,
    ) },
)
