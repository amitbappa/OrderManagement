package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.PaymentApi
import com.thinking.orderapplication.data.remote.dto.PaymentResponseDto
import com.thinking.orderapplication.domain.model.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import java.math.BigDecimal
import io.mockk.*

class PaymentRepositoryImplTest {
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
}
