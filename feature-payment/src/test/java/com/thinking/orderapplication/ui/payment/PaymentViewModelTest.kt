package com.thinking.orderapplication.ui.payment

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.config.FixedAppConfiguration
import com.thinking.orderapplication.data.local.PaymentSessionStore
import com.thinking.orderapplication.data.local.PendingPaymentIds
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.repository.*
import com.thinking.orderapplication.domain.common.ApiResult
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.*
import org.junit.*
import java.math.BigDecimal

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PaymentViewModelTest {
    private val session = SessionGeneration("payment-session")
    private var activeSession: SessionGeneration? = session
    private val accountSession = object : AccountSession {
        override suspend fun currentGeneration() = activeSession
        override suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean {
            if (generation != activeSession) return false
            update()
            return true
        }
    }
    private val dispatcher = StandardTestDispatcher()
    private val payments = mockk<PaymentRepository>()
    private val orders = mockk<OrderRepository>()
    private val store = mockk<PaymentSessionStore>()
    private lateinit var razorpayResults: RazorpayResultRouter

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { orders.getOrderDetails(30, OrderChannel.MARKET) } returns ApiResult.Success(order("CREATED"))
        coEvery { store.save(session, any(), any(), any(), any(), any()) } just Runs
        coEvery { store.acknowledgeFailure(session, any(), any(), any(), any()) } just Runs
        coEvery { store.clear(session, 10, 30, OrderChannel.MARKET) } just Runs
        coEvery { store.current(session) } returns PendingPaymentIds(10, 30, OrderChannel.MARKET, "rp_order_30")
        razorpayResults = RazorpayResultRouter(AccountScopedStateRegistry())
    }

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun `Market Debug uses the existing scoped supply payment and never initializes a replacement`() = runTest(dispatcher) {
        val pending = payment(PaymentStatus.PENDING).copy(method = PaymentMethod.SANDBOX)
        val paid = pending.copy(status = PaymentStatus.SUCCESS)
        coEvery { payments.getForOrder(30) } returnsMany listOf(ApiResult.Success(pending), ApiResult.Success(paid))
        coEvery { payments.processSyntheticSupply(10, SandboxPaymentScenario.SANDBOX_SUCCESS) } returns ApiResult.Success(paid)
        val vm = PaymentViewModel(SavedStateHandle(mapOf(PaymentViewModel.ORDER_ID_KEY to 30L)),
            payments, orders, store, razorpayResults, accountSession,
            configuration = FixedAppConfiguration("Fixture", marketBasketEnabled = true, marketBasketSandbox = true))
        vm.start(allowNewPayment = true)
        advanceUntilIdle()
        vm.select(SandboxPaymentScenario.SANDBOX_SUCCESS)
        vm.process()
        advanceUntilIdle()

        Assert.assertEquals(PaymentStatus.SUCCESS, vm.state.value.payment?.status)
        coVerify(exactly = 1) { payments.processSyntheticSupply(10, SandboxPaymentScenario.SANDBOX_SUCCESS) }
        coVerify(exactly = 0) { payments.process(any(), any()) }
        coVerify(exactly = 0) { payments.initialize(any()) }
        vm.viewModelScope.cancel()
    }

    @Test fun `initial backend payment remains pending with no selected outcome`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING))
        val vm = viewModel()
        advanceUntilIdle()

        Assert.assertEquals(PaymentStatus.PENDING, vm.state.value.payment?.status)
        Assert.assertNull(vm.state.value.selectedScenario)
        coVerify { store.save(session, 10, 30, OrderChannel.MARKET, null) }
    }

    @Test fun `closing the recovery scope discards a delayed payment response`() = runTest(dispatcher) {
        val response = CompletableDeferred<Payment>()
        coEvery { payments.getForOrder(30) } coAnswers { ApiResult.Success(response.await()) }
        val vm = viewModel()
        runCurrent()
        coVerify(exactly = 1) { payments.getForOrder(30) }

        vm.viewModelScope.cancel()
        response.complete(payment(PaymentStatus.PENDING))
        runCurrent()

        Assert.assertNull(vm.state.value.payment)
        coVerify(exactly = 0) { store.save(session, any(), any(), any(), any()) }
        coVerify(exactly = 0) { payments.initialize(any()) }
    }

    @Test fun `late recovery after account replacement cannot publish or initialize`() = runTest(dispatcher) {
        val response = CompletableDeferred<ApiResult<Payment>>()
        coEvery { payments.getForOrder(30) } coAnswers {
            response.await()
        }
        val vm = viewModel()
        runCurrent()
        activeSession = SessionGeneration("replacement")
        response.complete(ApiResult.Success(payment(PaymentStatus.PENDING)))
        runCurrent()

        Assert.assertNull(vm.state.value.payment)
        coVerify(exactly = 1) { store.save(session, 10, 30, OrderChannel.MARKET, null) }
        coVerify(exactly = 0) { payments.initialize(any()) }
        vm.viewModelScope.cancel()
    }

    @Test fun `late missing payment after logout never initializes a payment`() = runTest(dispatcher) {
        val response = CompletableDeferred<ApiResult<Payment>>()
        coEvery { payments.getForOrder(30) } coAnswers { response.await() }
        val vm = viewModel()
        runCurrent()
        activeSession = null
        response.complete(ApiResult.Error("Payment not found", 404))
        runCurrent()
        Assert.assertNull(vm.state.value.payment)
        coVerify(exactly = 0) { payments.initialize(any()) }
        vm.viewModelScope.cancel()
    }

    @Test fun `concurrent refreshes share the current route and publish once`() = runTest(dispatcher) {
        val response = CompletableDeferred<Payment>()
        coEvery { payments.getForOrder(30) } coAnswers { ApiResult.Success(response.await()) }
        val vm = viewModel()
        runCurrent()
        vm.refresh()
        vm.start(allowNewPayment = true)
        response.complete(payment(PaymentStatus.PENDING))
        runCurrent()
        coVerify(exactly = 1) { payments.getForOrder(30) }
        coVerify(exactly = 1) { store.save(session, 10, 30, OrderChannel.MARKET, null) }
        Assert.assertEquals(PaymentStatus.PENDING, vm.state.value.payment?.status)
        vm.viewModelScope.cancel()
    }

    @Test fun `a recovered route never initializes when the payment read returns missing`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Error("Payment not found", 404)
        val vm = viewModel(recoveredPaymentId = 10L)
        advanceUntilIdle()

        Assert.assertNull(vm.state.value.payment)
        Assert.assertEquals("Payment not found", vm.state.value.errorMessage)
        coVerify(exactly = 0) { payments.initialize(any()) }
        coVerify(exactly = 0) { payments.initializeRazorpay(any()) }
        coVerify(exactly = 0) { store.save(any(), any(), any(), any(), any()) }
        vm.viewModelScope.cancel()
    }

    @Test fun `a restored checkout destination without saved payment or live permission stays read only`() = runTest(dispatcher) {
        coEvery { store.current(session) } returns null
        coEvery { payments.getForOrder(30) } returns ApiResult.Error("Payment not found", 404)
        val vm = viewModel(allowNewPayment = false)
        advanceUntilIdle()
        vm.beginRazorpay()
        vm.retry()
        advanceUntilIdle()
        Assert.assertTrue(vm.state.value.existingPaymentRequired)
        coVerify(exactly = 0) { payments.initialize(any()) }
        coVerify(exactly = 0) { payments.initializeRazorpay(any()) }
        coVerify(exactly = 0) { payments.retry(any()) }
    }

    @Test fun `only a visible authoritative failure can be acknowledged`() = runTest(dispatcher) {
        val failure = payment(PaymentStatus.FAILED).copy(updatedAt = "2026-12-17T08:45:00Z")
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(failure)
        val vm = viewModel(allowNewPayment = false)
        advanceUntilIdle()
        vm.acknowledgeVisibleFailure(failure.copy(id = 20))
        vm.acknowledgeVisibleFailure(failure.copy(status = PaymentStatus.PENDING))
        coVerify(exactly = 0) { store.acknowledgeFailure(any(), any(), any(), any(), any()) }
        vm.acknowledgeVisibleFailure(failure)
        coVerify(exactly = 1) { store.acknowledgeFailure(session, 10, 30, OrderChannel.MARKET, failure.failureAcknowledgment()!!) }
    }

    @Test fun `a recovered route rejects a different payment for the same order`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING).copy(id = 11))
        val vm = viewModel(recoveredPaymentId = 10L)
        advanceUntilIdle()

        Assert.assertNull(vm.state.value.payment)
        Assert.assertEquals("This payment is not available for the order.", vm.state.value.errorMessage)
        coVerify(exactly = 0) { store.save(any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { payments.initialize(any()) }
        vm.viewModelScope.cancel()
    }

    @Test fun `missing Payment initializes once for the authoritative Order`() = runTest(dispatcher) {
        coEvery { store.current(session) } returns null
        val pending = payment(PaymentStatus.PENDING)
        coEvery { payments.getForOrder(30) } returns ApiResult.Error("Payment not found", 404)
        coEvery { payments.initialize(30) } returns ApiResult.Success(pending)
        val vm = viewModel()
        advanceUntilIdle()

        Assert.assertEquals(pending, vm.state.value.payment)
        Assert.assertFalse(vm.state.value.isInitializing)
        coVerify(exactly = 1) { payments.initialize(30) }
        coVerify(exactly = 1) { orders.getOrderDetails(30, OrderChannel.MARKET) }
    }

    @Test fun `initialization failure has no false Payment success`() = runTest(dispatcher) {
        coEvery { store.current(session) } returns null
        coEvery { payments.getForOrder(30) } returns ApiResult.Error("Payment not found", 404)
        coEvery { payments.initialize(30) } returns ApiResult.Error("Payment service unavailable", 500)
        val vm = viewModel()
        advanceUntilIdle()

        Assert.assertNull(vm.state.value.payment)
        Assert.assertFalse(vm.state.value.orderConfirmed)
        Assert.assertEquals("Payment service unavailable", vm.state.value.errorMessage)
    }

    @Test fun `reopening a known payment checks the original identity without initializing`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returnsMany listOf(
            ApiResult.Error("Payment not found", 404),
            ApiResult.Success(payment(PaymentStatus.PENDING).copy(id = 11)),
            ApiResult.Success(payment(PaymentStatus.FAILED)),
        )
        val vm = viewModel()
        advanceUntilIdle()
        Assert.assertTrue(vm.state.value.existingPaymentRequired)
        Assert.assertEquals("Payment not found", vm.state.value.errorMessage)
        vm.beginRazorpay()
        vm.refresh()
        advanceUntilIdle()
        Assert.assertNull(vm.state.value.payment)
        vm.refresh()
        advanceUntilIdle()

        Assert.assertEquals(10L, vm.state.value.payment?.id)
        Assert.assertEquals(PaymentStatus.FAILED, vm.state.value.payment?.status)
        coVerify(exactly = 1) { store.save(session, 10, 30, OrderChannel.MARKET, null, "PAY-X") }
        coVerify(exactly = 0) { store.clear(any(), any(), any(), any()) }
        coVerify(exactly = 0) { payments.initialize(any()) }
        coVerify(exactly = 0) { payments.initializeRazorpay(any()) }
        coVerify(exactly = 0) { payments.process(any(), any()) }
        coVerify(exactly = 0) { payments.retry(any()) }
    }

    @Test fun `authoritative order with a payment cannot initialize a missing payment without local state`() = runTest(dispatcher) {
        coEvery { store.current(session) } returns null
        coEvery { orders.getOrderDetails(30, OrderChannel.MARKET) } returns
            ApiResult.Success(order("CREATED").copy(paymentStatus = PaymentStatus.FAILED))
        coEvery { payments.getForOrder(30) } returns ApiResult.Error("Payment unavailable", 404)
        val vm = viewModel()
        advanceUntilIdle()

        Assert.assertTrue(vm.state.value.existingPaymentRequired)
        Assert.assertEquals("Payment unavailable", vm.state.value.errorMessage)
        coVerify(exactly = 0) { payments.initialize(any()) }
    }

    @Test fun `order or channel mismatch on a successful order response prevents payment access`() = runTest(dispatcher) {
        coEvery { orders.getOrderDetails(30, OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(order("CREATED").copy(id = 31)),
            ApiResult.Success(order("CREATED").copy(orderChannel = OrderChannel.FOOD)),
        )
        val vm = viewModel()
        advanceUntilIdle()
        Assert.assertEquals("This order is not available in this application.", vm.state.value.errorMessage)
        vm.refresh()
        advanceUntilIdle()
        Assert.assertNull(vm.state.value.payment)
        Assert.assertEquals("This order is not available in this application.", vm.state.value.errorMessage)
        coVerify(exactly = 0) { payments.getForOrder(any()) }
        coVerify(exactly = 0) { payments.initialize(any()) }
    }

    @Test fun `restored successful Payment is final clears recovery and never initializes or retries`() = runTest(dispatcher) {
        val successful = payment(PaymentStatus.SUCCESS, "CONFIRMED")
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(successful)
        val vm = viewModel()
        advanceUntilIdle()

        vm.retry()
        vm.process()
        advanceUntilIdle()

        Assert.assertEquals(successful, vm.state.value.payment)
        Assert.assertTrue(vm.state.value.orderConfirmed)
        coVerify(exactly = 1) { store.clear(session, 10, 30, OrderChannel.MARKET) }
        coVerify(exactly = 0) { payments.initialize(any()) }
        coVerify(exactly = 0) { payments.retry(any()) }
        coVerify(exactly = 0) { payments.process(any(), any()) }
    }

    @Test fun `existing failed Payment is preserved without creating another Payment`() = runTest(dispatcher) {
        val failed = payment(PaymentStatus.FAILED)
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(failed)
        val vm = viewModel()
        advanceUntilIdle()

        Assert.assertEquals(failed, vm.state.value.payment)
        coVerify(exactly = 0) { payments.initialize(any()) }
    }

    @Test fun `selecting success changes only the requested scenario`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING))
        val vm = viewModel(); advanceUntilIdle()
        vm.select(SandboxPaymentScenario.SANDBOX_SUCCESS)

        Assert.assertEquals(SandboxPaymentScenario.SANDBOX_SUCCESS, vm.state.value.selectedScenario)
        Assert.assertEquals(PaymentStatus.PENDING, vm.state.value.payment?.status)
        coVerify(exactly = 0) { payments.process(any(), any()) }
    }

    @Test fun `selecting failure changes only the requested scenario`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING))
        val vm = viewModel(); advanceUntilIdle()
        vm.select(SandboxPaymentScenario.SANDBOX_FAILURE)

        Assert.assertEquals(SandboxPaymentScenario.SANDBOX_FAILURE, vm.state.value.selectedScenario)
        Assert.assertEquals(PaymentStatus.PENDING, vm.state.value.payment?.status)
    }

    @Test fun `successful process reloads authoritative successful payment and order`() = runTest(dispatcher) {
        val pending = payment(PaymentStatus.PENDING)
        val successful = payment(PaymentStatus.SUCCESS, "CONFIRMED")
        coEvery { payments.getForOrder(30) } returnsMany listOf(ApiResult.Success(pending), ApiResult.Success(successful))
        coEvery { payments.process(10, SandboxPaymentScenario.SANDBOX_SUCCESS) } returns ApiResult.Success(successful)
        coEvery { orders.getOrderDetails(30, OrderChannel.MARKET) } returns ApiResult.Success(order("CONFIRMED"))
        val vm = viewModel(); advanceUntilIdle(); vm.select(SandboxPaymentScenario.SANDBOX_SUCCESS)
        vm.process(); advanceUntilIdle()

        Assert.assertEquals(PaymentStatus.SUCCESS, vm.state.value.payment?.status)
        Assert.assertTrue(vm.state.value.orderConfirmed)
        coVerify(exactly = 2) { payments.getForOrder(30) }
        coVerify { store.clear(session, 10, 30, OrderChannel.MARKET) }
    }

    @Test fun `failed process reloads authoritative failed payment`() = runTest(dispatcher) {
        val pending = payment(PaymentStatus.PENDING)
        val failed = payment(PaymentStatus.FAILED)
        coEvery { payments.getForOrder(30) } returnsMany listOf(ApiResult.Success(pending), ApiResult.Success(failed))
        coEvery { payments.process(10, SandboxPaymentScenario.SANDBOX_FAILURE) } returns ApiResult.Success(failed)
        coEvery { orders.getOrderDetails(30, OrderChannel.MARKET) } returns ApiResult.Success(order("CREATED"))
        val vm = viewModel(); advanceUntilIdle(); vm.select(SandboxPaymentScenario.SANDBOX_FAILURE)
        vm.process(); advanceUntilIdle()

        Assert.assertEquals(PaymentStatus.FAILED, vm.state.value.payment?.status)
        Assert.assertFalse(vm.state.value.orderConfirmed)
        coVerify(exactly = 2) { payments.getForOrder(30) }
    }

    @Test fun `request error keeps authoritative pending state and exposes safe error`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING))
        coEvery { payments.process(10, SandboxPaymentScenario.SANDBOX_SUCCESS) } returns ApiResult.Error("Payment service unavailable")
        val vm = viewModel(); advanceUntilIdle(); vm.select(SandboxPaymentScenario.SANDBOX_SUCCESS)
        vm.process(); advanceUntilIdle()

        Assert.assertEquals(PaymentStatus.PENDING, vm.state.value.payment?.status)
        Assert.assertEquals("Payment service unavailable", vm.state.value.errorMessage)
        Assert.assertFalse(vm.state.value.isProcessing)
    }

    @Test fun `manual refresh replaces payment with backend status`() = runTest(dispatcher) {
        val pending = payment(PaymentStatus.PENDING)
        val failed = payment(PaymentStatus.FAILED)
        coEvery { payments.getForOrder(30) } returnsMany listOf(ApiResult.Success(pending), ApiResult.Success(failed))
        coEvery { orders.getOrderDetails(30, OrderChannel.MARKET) } returns ApiResult.Success(order("CREATED"))
        val vm = viewModel(); advanceUntilIdle(); vm.refresh(); advanceUntilIdle()

        Assert.assertEquals(PaymentStatus.FAILED, vm.state.value.payment?.status)
        coVerify(exactly = 2) { payments.getForOrder(30) }
    }

    @Test fun `processing is ignored until an outcome is selected`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING))
        val vm = viewModel(); advanceUntilIdle(); vm.process(); advanceUntilIdle()
        coVerify(exactly = 0) { payments.process(any(), any()) }
    }

    @Test fun `duplicate processing is prevented`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING))
        coEvery { payments.process(10, any()) } coAnswers { kotlinx.coroutines.delay(100); ApiResult.Error("offline") }
        val vm = viewModel(); advanceUntilIdle(); vm.select(SandboxPaymentScenario.SANDBOX_SUCCESS)
        vm.process(); vm.process(); advanceUntilIdle()
        coVerify(exactly = 1) { payments.process(10, SandboxPaymentScenario.SANDBOX_SUCCESS) }
    }

    @Test fun `failed Payment retry uses existing Payment and Order identity`() = runTest(dispatcher) {
        val failed = payment(PaymentStatus.FAILED)
        val pending = payment(PaymentStatus.PENDING)
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(failed)
        coEvery { payments.retry(10) } returns ApiResult.Success(pending)
        val vm = viewModel()
        advanceUntilIdle()

        vm.retry()
        advanceUntilIdle()

        Assert.assertEquals(PaymentStatus.PENDING, vm.state.value.payment?.status)
        Assert.assertEquals(10L, vm.state.value.payment?.id)
        Assert.assertEquals(30L, vm.state.value.payment?.orderId)
        Assert.assertFalse(vm.state.value.orderConfirmed)
        coVerify(exactly = 1) { payments.retry(10) }
        coVerify(exactly = 0) { payments.initialize(any()) }
    }

    @Test fun `failed retry preserves FAILED and produces no false success`() = runTest(dispatcher) {
        val failed = payment(PaymentStatus.FAILED)
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(failed)
        coEvery { payments.retry(10) } returns ApiResult.Error("Retry unavailable", 500)
        val vm = viewModel()
        advanceUntilIdle()

        vm.retry()
        advanceUntilIdle()

        Assert.assertEquals(PaymentStatus.FAILED, vm.state.value.payment?.status)
        Assert.assertEquals("Retry unavailable", vm.state.value.errorMessage)
        Assert.assertFalse(vm.state.value.orderConfirmed)
    }

    @Test fun `duplicate retry taps are prevented`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.FAILED))
        coEvery { payments.retry(10) } coAnswers {
            kotlinx.coroutines.delay(100)
            ApiResult.Success(payment(PaymentStatus.PENDING))
        }
        val vm = viewModel()
        advanceUntilIdle()

        vm.retry()
        vm.retry()
        advanceUntilIdle()

        coVerify(exactly = 1) { payments.retry(10) }
        Assert.assertEquals(PaymentStatus.PENDING, vm.state.value.payment?.status)
    }

    @Test fun `pending Payment cannot use retry endpoint`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING))
        val vm = viewModel()
        advanceUntilIdle()

        vm.retry()
        advanceUntilIdle()

        coVerify(exactly = 0) { payments.retry(any()) }
        Assert.assertEquals(PaymentStatus.PENDING, vm.state.value.payment?.status)
    }

    @Test fun `Razorpay initialization persists provider correlation before Activity launch`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING).copy(method = PaymentMethod.RAZORPAY))
        coEvery { payments.initializeRazorpay(30) } returns ApiResult.Success(razorpayCheckout())
        val vm = viewModel()
        advanceUntilIdle()

        vm.beginRazorpay()
        advanceUntilIdle()

        Assert.assertEquals("rp_order_30", vm.state.value.razorpayCheckout?.providerOrderId)
        coVerify { store.save(session, 10, 30, OrderChannel.MARKET, "rp_order_30") }
    }

    @Test fun `restored Activity callback verifies only its persisted pending payment`() = runTest(dispatcher) {
        val pending = payment(PaymentStatus.PENDING)
        val successful = payment(PaymentStatus.SUCCESS, "CONFIRMED")
        coEvery { payments.getForOrder(30) } returnsMany listOf(ApiResult.Success(pending), ApiResult.Success(successful))
        coEvery { payments.verifyRazorpay(30, "rp_pay_30", "rp_order_30", "signature") } returns ApiResult.Success(successful)
        coEvery { orders.getOrderDetails(30, OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(order("CREATED")),
            ApiResult.Success(order("CONFIRMED")),
        )
        val vm = viewModel()
        advanceUntilIdle()

        razorpayResults.success(session, "rp_pay_30", "rp_order_30", "signature")
        advanceUntilIdle()

        coVerify(exactly = 1) { payments.verifyRazorpay(30, "rp_pay_30", "rp_order_30", "signature") }
        Assert.assertTrue(vm.state.value.orderConfirmed)
        Assert.assertNull(razorpayResults.result.value)
    }

    @Test fun `stale callback from another provider order is consumed without mutation`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING))
        val vm = viewModel()
        advanceUntilIdle()

        razorpayResults.success(session, "rp_pay_old", "rp_order_old", "signature")
        advanceUntilIdle()

        coVerify(exactly = 0) { payments.verifyRazorpay(any(), any(), any(), any()) }
        Assert.assertEquals(PaymentStatus.PENDING, vm.state.value.payment?.status)
        Assert.assertNull(razorpayResults.result.value)
    }

    @Test fun `wrong channel Order is rejected before Payment access or mutation`() = runTest(dispatcher) {
        coEvery { orders.getOrderDetails(30, OrderChannel.MARKET) } returns ApiResult.Error(
            "This order is not available in this application.",
            404,
        )

        val vm = viewModel()
        advanceUntilIdle()

        Assert.assertNull(vm.state.value.payment)
        Assert.assertEquals(
            "This order is not available in this application.",
            vm.state.value.errorMessage,
        )
        coVerify(exactly = 0) { payments.getForOrder(any()) }
        coVerify(exactly = 0) { payments.initialize(any()) }
        coVerify(exactly = 0) { payments.process(any(), any()) }
    }

    @Test fun `pending verification refresh releases spinner and checkout without assuming payment success`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING))
        coEvery { payments.initializeRazorpay(30) } returns ApiResult.Success(razorpayCheckout())
        coEvery { payments.verifyRazorpay(30,"rp_pay_30","rp_order_30","signature") } returns ApiResult.Success(payment(PaymentStatus.PENDING))
        val vm=viewModel();advanceUntilIdle();vm.beginRazorpay();advanceUntilIdle()
        vm.razorpaySuccess("rp_pay_30","rp_order_30","signature");advanceUntilIdle()
        Assert.assertFalse(vm.state.value.isVerifying);Assert.assertNull(vm.state.value.razorpayCheckout)
        Assert.assertEquals(PaymentStatus.PENDING,vm.state.value.payment?.status);coVerify(exactly=0){store.clear(session, 10, 30, OrderChannel.MARKET)}
    }
    @Test fun `refresh failure after verification clears busy state but preserves recovery session`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returnsMany listOf(ApiResult.Success(payment(PaymentStatus.PENDING)),ApiResult.Error("synthetic timeout",503))
        coEvery { payments.verifyRazorpay(30,"rp_pay_30","rp_order_30","signature") } returns ApiResult.Success(payment(PaymentStatus.SUCCESS,"SHIPPED"))
        val vm=viewModel();advanceUntilIdle();vm.razorpaySuccess("rp_pay_30","rp_order_30","signature");advanceUntilIdle()
        Assert.assertFalse(vm.state.value.isVerifying);Assert.assertNull(vm.state.value.razorpayCheckout)
        Assert.assertEquals("synthetic timeout",vm.state.value.errorMessage);coVerify(exactly=0){store.clear(session, 10, 30, OrderChannel.MARKET)}
    }
    @Test fun `successful late capture with shipped order clears recovery using authoritative state`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returnsMany listOf(ApiResult.Success(payment(PaymentStatus.PENDING)),ApiResult.Success(payment(PaymentStatus.SUCCESS,"SHIPPED")))
        coEvery { payments.verifyRazorpay(30,"rp_pay_30","rp_order_30","signature") } returns ApiResult.Success(payment(PaymentStatus.SUCCESS,"SHIPPED"))
        coEvery { orders.getOrderDetails(30,OrderChannel.MARKET) } returns ApiResult.Success(order("SHIPPED"))
        val vm=viewModel();advanceUntilIdle();vm.razorpaySuccess("rp_pay_30","rp_order_30","signature");advanceUntilIdle()
        Assert.assertFalse(vm.state.value.isVerifying);Assert.assertTrue(vm.state.value.orderConfirmed);coVerify(exactly=1){store.clear(session, 10, 30, OrderChannel.MARKET)}
    }

    @Test fun `refund state cannot initiate another checkout even through direct ViewModel action`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.REFUND_PENDING))
        val vm=viewModel();advanceUntilIdle();vm.beginRazorpay();advanceUntilIdle()
        coVerify(exactly=0){payments.initializeRazorpay(any())}
    }

    private fun viewModel(recoveredPaymentId: Long? = null, allowNewPayment: Boolean = true) = PaymentViewModel(
        SavedStateHandle(mapOf("orderId" to 30L, PaymentViewModel.RECOVERED_PAYMENT_ID_KEY to recoveredPaymentId)),
        payments,
        orders,
        store,
        razorpayResults,
        accountSession,
    ).also { it.start(allowNewPayment) }

    @Test fun `sandbox payment does not initialize Razorpay`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment(PaymentStatus.PENDING))
        val vm = viewModel()
        advanceUntilIdle()
        vm.beginRazorpay()
        advanceUntilIdle()
        coVerify(exactly = 0) { payments.initializeRazorpay(any()) }
        Assert.assertNull(vm.state.value.razorpayCheckout)
    }

    private fun payment(status: PaymentStatus, orderStatus: String = "CREATED") = Payment(
        10, "PAY-X", BigDecimal("500.00"), PaymentMethod.SANDBOX, "INR", status,
        30, "ORD-30", orderStatus, null, null,
    )

    private fun razorpayCheckout() = RazorpayCheckout(
        paymentId = 10,
        paymentReference = "PAY-X",
        keyId = "rzp_test_demo",
        providerOrderId = "rp_order_30",
        amountMinor = 50_000,
        amount = BigDecimal("500.00"),
        currency = "INR",
    )

    private fun order(status: String) = Order(
        id = 30, orderNumber = "ORD-30", status = status,
        totalAmount = BigDecimal("500.00"), createdAt = null, items = emptyList(),
    )
}
