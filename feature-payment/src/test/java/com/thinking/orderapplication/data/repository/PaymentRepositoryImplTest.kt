package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.domain.auth.SessionGeneration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import com.thinking.orderapplication.data.remote.api.PaymentApi
import com.thinking.orderapplication.data.remote.dto.PaymentResponseDto
import com.thinking.orderapplication.domain.model.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import java.math.BigDecimal
import io.mockk.*
import com.thinking.orderapplication.domain.common.ApiResult
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.IOException

class PaymentRepositoryImplTest {
 @Test fun `recovery request retains its generation and propagates cancellation`() = runTest {
  val generation = SessionGeneration("payment-fixture")
  val api = mockk<PaymentApi>()
  val cancellation = CancellationException("disposed payment route")
  coEvery { api.getForOrder(30, generation) } throws cancellation
  val repository = PaymentRepositoryImpl(api, Gson())
  val error = runCatching { withContext(generation) { repository.getForOrder(30) } }.exceptionOrNull()
  assertTrue(error is CancellationException)
  assertEquals(cancellation.message, error?.message)
  coVerify(exactly = 1) { api.getForOrder(30, generation) }
 }

 @Test fun `initialization preserves backend Payment identity amount method and status`() = runTest {
  val api=mockk<PaymentApi>(); val dto=PaymentResponseDto(10,"PAY-X",BigDecimal("500.00"),"SANDBOX","INR","PENDING",30,"ORD-30","CREATED",null,null)
  coEvery { api.initialize(30, any()) } returns Response.success(201, dto)
  val result=PaymentRepositoryImpl(api,Gson()).initialize(30) as ApiResult.Success
  assertEquals(10L,result.data.id); assertEquals("PAY-X",result.data.paymentReference)
  assertEquals(BigDecimal("500.00"),result.data.amount); assertEquals(PaymentMethod.SANDBOX,result.data.method)
  assertEquals(PaymentStatus.PENDING,result.data.status); assertEquals(30L,result.data.orderId)
  coVerify(exactly=1) { api.initialize(30, match { it.method == "SANDBOX" }) }
 }
 @Test fun `maps backend amount currency and identifiers`() = runTest {
  val api=mockk<PaymentApi>(); val dto=PaymentResponseDto(10,"PAY-X",BigDecimal("500.00"),"SANDBOX","INR","PENDING",30,"ORD-30","CREATED",null,null)
  coEvery { api.getForOrder(30) } returns Response.success(dto)
  val result=PaymentRepositoryImpl(api,Gson()).getForOrder(30) as com.thinking.orderapplication.domain.common.ApiResult.Success
  assertEquals(BigDecimal("500.00"),result.data.amount); assertEquals("INR",result.data.currency); assertEquals(30,result.data.orderId)
 }
 @Test fun `process sends only selected sandbox scenario`() = runTest {
  val api=mockk<PaymentApi>(); val dto=PaymentResponseDto(10,"PAY-X",BigDecimal.ONE,"SANDBOX","INR","FAILED",30,"ORD","CREATED",null,null)
  coEvery { api.process(10, any()) } returns Response.success(dto)
  PaymentRepositoryImpl(api,Gson()).process(10,SandboxPaymentScenario.SANDBOX_FAILURE)
  coVerify { api.process(10, match { it.scenario == "SANDBOX_FAILURE" }) }
 }
 @Test fun `SUCCESS FAILED and PENDING map exactly from backend`() = runTest {
  val api=mockk<PaymentApi>(); val repository=PaymentRepositoryImpl(api,Gson())
  for (status in PaymentStatus.entries) {
   val dto=PaymentResponseDto(10,"PAY-X",BigDecimal.ONE,"SANDBOX","INR",status.name,30,"ORD","CREATED",null,null)
   coEvery { api.getForOrder(30) } returns Response.success(dto)
   assertEquals(status,(repository.getForOrder(30) as ApiResult.Success).data.status)
  }
 }
 @Test fun `retry uses existing Payment ID and preserves backend response`() = runTest {
  val api=mockk<PaymentApi>(); val dto=PaymentResponseDto(10,"PAY-X",BigDecimal.ONE,"SANDBOX","INR","PENDING",30,"ORD","CREATED",null,null)
  coEvery { api.retry(10) } returns Response.success(dto)
  val result=PaymentRepositoryImpl(api,Gson()).retry(10) as ApiResult.Success
  assertEquals(10L,result.data.id); assertEquals(30L,result.data.orderId); assertEquals(PaymentStatus.PENDING,result.data.status)
  coVerify(exactly=1) { api.retry(10) }
 }
 @Test fun `HTTP and network failures never produce Payment success`() = runTest {
  val api=mockk<PaymentApi>(); val repository=PaymentRepositoryImpl(api,Gson())
  coEvery { api.getForOrder(30) } returns Response.error(500,"{}".toResponseBody("application/json".toMediaType()))
  val serverError=repository.getForOrder(30)
  assertTrue(serverError is ApiResult.Error); assertEquals(500,(serverError as ApiResult.Error).statusCode)
  coEvery { api.getForOrder(30) } throws IOException("offline")
  val networkError=repository.getForOrder(30)
  assertTrue(networkError is ApiResult.Error); assertNull((networkError as ApiResult.Error).statusCode)
 }
 @Test fun `unknown Payment status is safe and never defaults to SUCCESS`() = runTest {
  val api=mockk<PaymentApi>(); val dto=PaymentResponseDto(10,"PAY-X",BigDecimal.ONE,"SANDBOX","INR","FUTURE_STATUS",30,"ORD","CREATED",null,null)
  coEvery { api.getForOrder(30) } returns Response.success(dto)
  val result=PaymentRepositoryImpl(api,Gson()).getForOrder(30)
  assertTrue(result is ApiResult.Error)
  assertEquals("The payment response could not be processed.",(result as ApiResult.Error).message)
 }
}
