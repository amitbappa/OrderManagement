package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.domain.auth.SessionGeneration
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import com.thinking.orderapplication.data.remote.api.PaymentApi
import com.thinking.orderapplication.data.remote.dto.*
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.repository.PaymentRepository
import com.thinking.orderapplication.domain.common.ApiResult
import java.io.IOException
import javax.inject.Inject

class PaymentRepositoryImpl @Inject constructor(private val api: PaymentApi, private val gson: Gson,
    @javax.inject.Named("syntheticSupplyCheckout") private val supplyTaxQa: Boolean = false,
) : PaymentRepository {
    override suspend fun initialize(orderId: Long) = if (supplyTaxQa) ApiResult.Error("Synthetic payment was not created.") else execute { api.initialize(orderId, InitializePaymentRequestDto(), coroutineContext[SessionGeneration]) }
    override suspend fun process(paymentId: Long, scenario: SandboxPaymentScenario) =
        if (supplyTaxQa) processSyntheticSupply(paymentId, scenario) else execute {
            api.process(paymentId, SandboxPaymentRequestDto(scenario.name), coroutineContext[SessionGeneration])
        }
    override suspend fun processSyntheticSupply(paymentId: Long, scenario: SandboxPaymentScenario) =
        execute { api.processSupply(paymentId, SandboxPaymentRequestDto(scenario.name), coroutineContext[SessionGeneration]) }
    override suspend fun getForOrder(orderId: Long) = execute { api.getForOrder(orderId, coroutineContext[SessionGeneration]) }
    override suspend fun retry(paymentId: Long) =
        if (supplyTaxQa) retrySyntheticSupply(paymentId) else execute { api.retry(paymentId, coroutineContext[SessionGeneration]) }
    override suspend fun retrySyntheticSupply(paymentId: Long) =
        execute { api.retrySupply(paymentId, coroutineContext[SessionGeneration]) }
    override suspend fun initializeRazorpay(orderId: Long) = if (supplyTaxQa)
        ApiResult.Error("Live payment is unavailable in supply tax QA.") else try {
        val response = api.initializeRazorpay(orderId, coroutineContext[SessionGeneration]); val body = response.body()
        if (response.isSuccessful && body != null) ApiResult.Success(body.toDomain()) else ApiResult.Error("Razorpay checkout could not be initialized.", response.code())
    } catch (cancelled: CancellationException) { throw cancelled }
      catch (_: Exception) { ApiResult.Error("Unable to initialize Razorpay checkout. Refresh before retrying.") }
    override suspend fun verifyRazorpay(orderId: Long, paymentId: String, providerOrderId: String, signature: String) = if (supplyTaxQa) ApiResult.Error("Live payment is unavailable in supply tax QA.") else execute { api.verifyRazorpay(orderId, RazorpayVerificationRequestDto(paymentId, providerOrderId, signature), coroutineContext[SessionGeneration]) }

    private suspend fun execute(call: suspend () -> retrofit2.Response<PaymentResponseDto>): ApiResult<Payment> = try {
        val response = call(); val body = response.body()
        if (response.isSuccessful && body != null) ApiResult.Success(body.toDomain())
        else if (response.isSuccessful) ApiResult.Error("The server returned an empty payment response.", response.code())
        else ApiResult.Error(runCatching { gson.fromJson(response.errorBody()?.string(), ErrorResponseDto::class.java).message }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: defaultMessage(response.code()), response.code())
    } catch (cancelled: CancellationException) { throw cancelled }
      catch (_: IOException) { ApiResult.Error("Unable to reach the server. Refresh payment status before trying again.") }
      catch (_: Exception) { ApiResult.Error("The payment response could not be processed.") }

    private fun defaultMessage(code: Int) = when (code) {
        400 -> "The order or sandbox request is invalid."
        401, 403 -> "Your session has expired. Please log in again."
        404 -> "The payment or order was not found, or the sandbox is unavailable."
        409 -> "The payment is already complete or is not in a valid state."
        else -> "The payment service could not complete the request."
    }
}
