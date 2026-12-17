package com.thinking.marketorder

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.data.local.PaymentSessionStore
import com.thinking.orderapplication.di.AppConfigurationModule
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.PaymentRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.ui.payment.PaymentViewModel
import com.thinking.orderapplication.ui.payment.RazorpayResultRouter
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MarketPaymentIsolationTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun `Market rejects FOOD Order before Payment access`() = runTest(dispatcher) {
        assertEquals(com.thinking.orderapplication.config.OrderChannel.MARKET, AppConfigurationModule.provideOrderChannelProvider().orderChannel)
        val orders = mockk<OrderRepository>()
        val channel = AppConfigurationModule.provideOrderChannelProvider().orderChannel
        val resolver = AppConfigurationModule.provideScreenOrderChannelResolver()
        coEvery { orders.getOrderDetails(30, channel) } returns ApiResult.Error("The order is not available.", 404)
        val payments = mockk<PaymentRepository>(relaxed = true)
        val store = mockk<PaymentSessionStore>(relaxed = true)

        val accountSession = object : AccountSession {
            override suspend fun currentGeneration() = SessionGeneration("fixed-channel")
            override suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean {
                update()
                return true
            }
        }
        val vm = PaymentViewModel(
            SavedStateHandle(mapOf("orderId" to 30L)),
            payments,
            orders,
            store,
            RazorpayResultRouter(AccountScopedStateRegistry()),
            accountSession,
            resolver,
        )
        vm.start()
        advanceUntilIdle()

        assertNull(vm.state.value.payment)
        assertEquals("This order is not available in this application.", vm.state.value.errorMessage)
        coVerify(exactly = 0) { payments.getForOrder(any()) }
        coVerify(exactly = 0) { payments.initialize(any()) }
        coVerify(exactly = 0) { payments.process(any(), any()) }
    }
}
