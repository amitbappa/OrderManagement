package com.thinking.orderapplication.ui.payment

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.data.local.PaymentSessionStore
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.repository.*
import com.thinking.orderapplication.ui.common.ApiResult
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*
import org.junit.*
import java.math.BigDecimal

class PaymentViewModelTest {
 private val dispatcher=StandardTestDispatcher(); private val payments=mockk<PaymentRepository>(); private val orders=mockk<OrderRepository>(); private val store=mockk<PaymentSessionStore>()
 @Before fun setUp(){ Dispatchers.setMain(dispatcher); coEvery { store.save(any(),any()) } just Runs; coEvery { store.clear() } just Runs }
 @After fun tearDown(){ Dispatchers.resetMain() }
 @Test fun `loads existing pending payment and stores safe ids`()=runTest(dispatcher){
  val payment=payment(PaymentStatus.PENDING); coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment)
  val vm=PaymentViewModel(SavedStateHandle(mapOf("orderId" to 30L)),payments,orders,store); advanceUntilIdle()
  Assert.assertEquals(PaymentStatus.PENDING,vm.state.value.payment?.status); coVerify { store.save(10,30) }
 }
 @Test fun `duplicate processing is prevented`()=runTest(dispatcher){
  val payment=payment(PaymentStatus.PENDING); coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment)
  coEvery { payments.process(10,any()) } coAnswers { kotlinx.coroutines.delay(100); ApiResult.Error("offline") }
  val vm=PaymentViewModel(SavedStateHandle(mapOf("orderId" to 30L)),payments,orders,store); advanceUntilIdle(); vm.process(); vm.process(); advanceUntilIdle()
  coVerify(exactly=1) { payments.process(10,any()) }
 }
 private fun payment(status:PaymentStatus)=Payment(10,"PAY-X",BigDecimal("500.00"),PaymentMethod.SANDBOX,"INR",status,30,"ORD-30","CREATED",null,null)
}
