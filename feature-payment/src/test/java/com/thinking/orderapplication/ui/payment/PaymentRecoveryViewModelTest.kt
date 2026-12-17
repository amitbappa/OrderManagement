package com.thinking.orderapplication.ui.payment

import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.config.OrderChannel.FOOD
import com.thinking.orderapplication.config.OrderChannel.MARKET
import com.thinking.orderapplication.data.local.LegacyPaymentVerification
import com.thinking.orderapplication.data.local.PaymentSessionStore
import com.thinking.orderapplication.data.local.PendingPaymentIds
import com.thinking.orderapplication.data.local.SessionPendingPayment
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.Payment
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.PaymentStatus
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.PaymentRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentRecoveryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val signedIn = SessionGeneration("signed-in")
    private val sessions = MutableStateFlow<SessionGeneration?>(signedIn)
    private val pending = MutableStateFlow<SessionPendingPayment?>(null)
    private val legacy = PendingPaymentIds(20, 30, FOOD, "fixture-provider")
    private var candidate: PendingPaymentIds? = legacy
    private val store = mockk<PaymentSessionStore>()
    private val orders = mockk<OrderRepository>()
    private val payments = mockk<PaymentRepository>()
    private lateinit var vm: PaymentRecoveryViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        every { store.sessionGenerations } returns sessions
        every { store.pending } returns pending
        coEvery { store.current(any()) } answers {
            pending.value?.takeIf { it.generation == firstArg<SessionGeneration>() && it.generation == sessions.value }?.ids
        }
        coEvery { store.clearVerified(any()) } answers {
            if (pending.value == firstArg<SessionPendingPayment>()) pending.value = null
        }
        coEvery { store.clearFailureAcknowledgment(any()) } answers {
            val context = firstArg<SessionPendingPayment>()
            if (pending.value == context && context.generation == sessions.value) {
                context.copy(ids = context.ids.copy(acknowledgedFailure = null)).also { pending.value = it }
            } else null
        }
        coEvery { store.migrateLegacy(any(), any()) } coAnswers {
            val generation = firstArg<SessionGeneration>()
            val record = candidate
            if (record == null || generation != sessions.value) return@coAnswers false
            val verify = secondArg<suspend (PendingPaymentIds) -> LegacyPaymentVerification>()
            val result = verify(record)
            if (sessions.value != generation || candidate != record) return@coAnswers false
            when (result) {
                LegacyPaymentVerification.Retry -> true
                LegacyPaymentVerification.Rejected -> false
                is LegacyPaymentVerification.Verified -> {
                    pending.value = SessionPendingPayment(generation, record.copy(channel = result.channel))
                    candidate = null
                    false
                }
            }
        }
        coEvery { store.navigateIfCurrent(any(), any()) } answers {
            val context = firstArg<SessionPendingPayment>()
            if (pending.value == context && sessions.value == context.generation) secondArg<() -> Unit>()()
        }
        coEvery { orders.getOrderDetails(30, FOOD) } returns ApiResult.Success(order(FOOD))
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment())
        vm = PaymentRecoveryViewModel(store, orders, payments)
    }

    @After
    fun teardown() {
        vm.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `a 503 during startup recovers on the same generation without a restart`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returnsMany listOf(
            ApiResult.Error("Temporary service failure", 503),
            ApiResult.Success(payment()),
        )

        vm.observeLegacyRecovery()
        runCurrent()
        assertNull(vm.pending.value)
        assertEquals(legacy, candidate)
        advanceTimeBy(1_999)
        coVerify(exactly = 1) { payments.getForOrder(30) }
        advanceUntilIdle()

        assertEquals(SessionPendingPayment(signedIn, legacy), vm.pending.value)
        assertNull(candidate)
        coVerify(exactly = 2) { orders.getOrderDetails(30, FOOD) }
        coVerify(exactly = 2) { payments.getForOrder(30) }
        verifyNoMutations()
    }

    @Test
    fun `an offline startup recovers after connectivity returns`() = runTest(dispatcher) {
        var connected = false
        coEvery { orders.getOrderDetails(30, FOOD) } answers {
            if (connected) ApiResult.Success(order(FOOD)) else ApiResult.Error("Offline")
        }

        vm.observeLegacyRecovery()
        runCurrent()
        assertNull(vm.pending.value)
        coVerify(exactly = 0) { payments.getForOrder(any()) }

        connected = true
        advanceUntilIdle()

        assertEquals(SessionPendingPayment(signedIn, legacy), vm.pending.value)
        coVerify(exactly = 1) { payments.getForOrder(30) }
        verifyNoMutations()
    }

    @Test
    fun `persistent 503 exhausts five attempts and keeps the record private`() = runTest(dispatcher) {
        coEvery { orders.getOrderDetails(30, FOOD) } returns ApiResult.Error("Offline", 503)

        vm.observeLegacyRecovery()
        advanceUntilIdle()
        vm.observeLegacyRecovery()
        advanceTimeBy(300_000)
        runCurrent()

        coVerify(exactly = 5) { orders.getOrderDetails(30, FOOD) }
        coVerify(exactly = 0) { payments.getForOrder(any()) }
        assertEquals(legacy, candidate)
        assertNull(vm.pending.value)
    }

    @Test
    fun `logout cancels an ownership request still in flight`() = runTest(dispatcher) {
        val cancelled = CompletableDeferred<Unit>()
        coEvery { orders.getOrderDetails(30, FOOD) } coAnswers {
            try {
                awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        }

        vm.observeLegacyRecovery()
        runCurrent()
        sessions.value = null
        runCurrent()

        assertTrue(cancelled.isCompleted)
        assertNull(vm.pending.value)
        coVerify(exactly = 1) { orders.getOrderDetails(30, FOOD) }
        coVerify(exactly = 0) { payments.getForOrder(any()) }
    }

    @Test
    fun `replacement cancels verification and stale navigation for the previous account`() = runTest(dispatcher) {
        val cancelled = CompletableDeferred<Unit>()
        coEvery { payments.getForOrder(30) } coAnswers {
            try {
                awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        }

        vm.observeLegacyRecovery()
        runCurrent()
        candidate = null // Account teardown clears the former account's record before publishing the new generation.
        sessions.value = SessionGeneration("replacement")
        advanceUntilIdle()

        assertTrue(cancelled.isCompleted)
        assertNull(vm.pending.value)
        vm.restoreIfCurrent(SessionPendingPayment(signedIn, legacy), { true }) { error("Stale navigation") }
        coVerify(exactly = 1) { payments.getForOrder(30) }
        verifyNoMutations()
    }

    @Test
    fun `definitive ownership rejection stops before checking payment`() = runTest(dispatcher) {
        coEvery { orders.getOrderDetails(30, FOOD) } returns ApiResult.Error("Not owned", 404)

        vm.observeLegacyRecovery()
        advanceUntilIdle()

        coVerify(exactly = 1) { orders.getOrderDetails(30, FOOD) }
        coVerify(exactly = 0) { payments.getForOrder(any()) }
        assertEquals(legacy, candidate)
        assertNull(vm.pending.value)
    }

    @Test
    fun `a different payment identity never migrates or retries`() = runTest(dispatcher) {
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(payment().copy(id = 21))

        vm.observeLegacyRecovery()
        advanceUntilIdle()

        coVerify(exactly = 1) { payments.getForOrder(30) }
        assertNull(vm.pending.value)
        assertEquals(legacy, candidate)
        verifyNoMutations()
    }

    @Test
    fun `concurrent observer starts perform one verification and navigate once per payment`() = runTest(dispatcher) {
        val response = CompletableDeferred<Payment>()
        coEvery { payments.getForOrder(30) } coAnswers { ApiResult.Success(response.await()) }
        vm.observeLegacyRecovery()
        runCurrent()

        vm.observeLegacyRecovery()
        runCurrent()
        coVerify(exactly = 1) { payments.getForOrder(30) }
        response.complete(payment())
        advanceUntilIdle()

        var navigations = 0
        val recovered = checkNotNull(vm.pending.value)
        vm.restoreIfCurrent(recovered, { true }) { navigations++ }
        vm.restoreIfCurrent(recovered, { true }) { navigations++ }
        val updated = recovered.copy(ids = recovered.ids.copy(providerOrderId = "updated-provider"))
        pending.value = updated
        vm.restoreIfCurrent(updated, { true }) { navigations++ }

        assertEquals(1, navigations)
        verifyNoMutations()
    }

    @Test
    fun `new navigation wins over a delayed read and a fresh process can retry`() = runTest(dispatcher) {
        val response = CompletableDeferred<Payment>()
        coEvery { payments.getForOrder(30) } coAnswers { ApiResult.Success(response.await()) }
        val recovered = SessionPendingPayment(signedIn, legacy)
        pending.value = recovered
        var eligible = true
        launch { vm.restoreIfCurrent(recovered, { eligible }) { error("Late navigation") } }
        runCurrent()
        eligible = false
        response.complete(payment())
        advanceUntilIdle()
        assertEquals(recovered, pending.value)

        val restarted = PaymentRecoveryViewModel(store, orders, payments)
        var navigations = 0
        restarted.restoreIfCurrent(recovered, { true }) { navigations++ }
        restarted.restoreIfCurrent(recovered, { true }) { navigations++ }
        assertEquals(1, navigations)
        restarted.viewModelScope.cancel()
        verifyNoMutations()
    }

    @Test
    fun `an unrelated row timestamp change keeps acknowledged failure out of startup navigation`() = runTest(dispatcher) {
        val failed = payment().copy(status = PaymentStatus.FAILED, updatedAt = "2026-12-17T08:45:00")
        val acknowledged = SessionPendingPayment(signedIn, legacy.copy(acknowledgedFailure = failed.failureAcknowledgment()))
        pending.value = acknowledged
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(failed.copy(updatedAt = "2026-12-17T09:20:00"))

        var navigations = 0
        vm.restoreIfCurrent(acknowledged, { true }) { navigations++ }

        assertEquals(0, navigations)
        assertEquals(acknowledged, pending.value)
        coVerify(exactly = 1) { payments.getForOrder(30) }
        verifyNoMutations()
    }

    @Test
    fun `verified retry on the same payment clears the acknowledgment and a later failure can recover`() = runTest(dispatcher) {
        val failed = payment().copy(status = PaymentStatus.FAILED, updatedAt = "original")
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(failed)
        val recovered = SessionPendingPayment(signedIn, legacy.copy(acknowledgedFailure = failed.failureAcknowledgment()))
        pending.value = recovered
        vm.restoreIfCurrent(recovered, { true }) { error("Acknowledged failure reopened") }
        assertEquals(recovered, pending.value)

        // A retry can update the same Backend payment row and keep its reference.
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(failed.copy(status = PaymentStatus.PENDING))
        var navigations = 0
        vm.restoreIfCurrent(recovered, { true }) { navigations++ }
        assertEquals(1, navigations)
        val retried = checkNotNull(pending.value)
        assertNull(retried.ids.acknowledgedFailure)

        coEvery { payments.getForOrder(30) } returns ApiResult.Success(failed.copy(updatedAt = "after retry"))
        val restarted = PaymentRecoveryViewModel(store, orders, payments)
        restarted.restoreIfCurrent(retried, { true }) { navigations++ }
        assertEquals(2, navigations)
        restarted.viewModelScope.cancel()
        verifyNoMutations()
    }

    @Test
    fun `acknowledgment of an old payment leaves a newly owned attempt recoverable`() = runTest(dispatcher) {
        val prior = SessionPendingPayment(signedIn, legacy.copy(acknowledgedFailure = "fixture-payment"))
        val newAttempt = prior.copy(ids = legacy.copy(paymentId = 21, providerOrderId = null))
        pending.value = newAttempt
        coEvery { payments.getForOrder(30) } returns ApiResult.Success(
            payment().copy(id = 21, paymentReference = "another-payment", status = PaymentStatus.FAILED),
        )

        var navigations = 0
        vm.restoreIfCurrent(prior, { true }) { error("Obsolete attempt reopened") }
        vm.restoreIfCurrent(newAttempt, { true }) { navigations++ }

        assertEquals(1, navigations)
        coVerify(exactly = 1) { payments.getForOrder(30) }
        verifyNoMutations()
    }

    @Test
    fun `uncertain startup retries only reads and success retires its matching record`() = runTest(dispatcher) {
        val recovered = SessionPendingPayment(signedIn, legacy)
        pending.value = recovered
        coEvery { payments.getForOrder(30) } returnsMany listOf(
            ApiResult.Error("Temporarily unavailable", 503),
            ApiResult.Success(payment().copy(status = PaymentStatus.SUCCESS)),
        )
        launch { vm.restoreIfCurrent(recovered, { true }) { error("Success reopened Payment") } }
        runCurrent()
        assertEquals(recovered, pending.value)
        advanceUntilIdle()
        assertNull(pending.value)
        coVerify(exactly = 2) { payments.getForOrder(30) }
        coVerify(exactly = 1) { store.clearVerified(recovered) }
        verifyNoMutations()
    }

    @Test
    fun `startup deduplication and verification do not cross sign-in generations`() = runTest(dispatcher) {
        val recovered = SessionPendingPayment(signedIn, legacy)
        pending.value = recovered
        var navigations = 0
        vm.restoreIfCurrent(recovered, { true }) { navigations++ }

        val replacement = SessionGeneration("replacement")
        sessions.value = replacement
        val newContext = recovered.copy(generation = replacement)
        pending.value = newContext
        vm.restoreIfCurrent(recovered, { true }) { error("Obsolete account navigated") }
        vm.restoreIfCurrent(newContext, { true }) { navigations++ }
        assertEquals(2, navigations)
        verifyNoMutations()
    }

    @Test
    fun `combined app obtains an unknown legacy channel from the owned order`() = runTest(dispatcher) {
        candidate = legacy.copy(channel = null)
        coEvery { orders.getOrderDetails(30, null) } returns ApiResult.Success(order(MARKET))

        vm.observeLegacyRecovery()
        advanceUntilIdle()

        assertEquals(SessionPendingPayment(signedIn, legacy.copy(channel = MARKET)), vm.pending.value)
        coVerify(exactly = 1) { orders.getOrderDetails(30, null) }
    }

    @Test
    fun `fixed FOOD uses the FOOD scope for a channel-less candidate`() = runTest(dispatcher) {
        candidate = legacy.copy(channel = null)

        vm.observeLegacyRecovery(FOOD)
        advanceUntilIdle()

        assertEquals(SessionPendingPayment(signedIn, legacy), vm.pending.value)
        coVerify(exactly = 1) { orders.getOrderDetails(30, FOOD) }
    }

    @Test
    fun `fixed MARKET uses the MARKET scope through a successful retry`() = runTest(dispatcher) {
        candidate = legacy.copy(channel = null)
        coEvery { orders.getOrderDetails(30, MARKET) } returnsMany listOf(
            ApiResult.Error("Try again", 503),
            ApiResult.Success(order(MARKET)),
        )

        vm.observeLegacyRecovery(MARKET)
        advanceUntilIdle()

        assertEquals(SessionPendingPayment(signedIn, legacy.copy(channel = MARKET)), vm.pending.value)
        coVerify(exactly = 2) { orders.getOrderDetails(30, MARKET) }
    }

    @Test
    fun `fixed MARKET rejects a FOOD candidate without making requests`() = runTest(dispatcher) {
        vm.observeLegacyRecovery(MARKET)
        advanceUntilIdle()

        coVerify(exactly = 0) { orders.getOrderDetails(any(), any()) }
        coVerify(exactly = 0) { payments.getForOrder(any()) }
        assertNull(vm.pending.value)
    }

    @Test
    fun `the returned order channel must match the requested channel`() = runTest(dispatcher) {
        coEvery { orders.getOrderDetails(30, FOOD) } returns ApiResult.Success(order(MARKET))

        vm.observeLegacyRecovery()
        advanceUntilIdle()

        coVerify(exactly = 0) { payments.getForOrder(any()) }
        assertNull(vm.pending.value)
    }

    private fun order(channel: OrderChannel) =
        Order(30, "fixture-order", "CREATED", BigDecimal.TEN, null, emptyList(), orderChannel = channel)

    private fun payment() = Payment(
        20, "fixture-payment", BigDecimal.TEN, PaymentMethod.RAZORPAY, "INR",
        PaymentStatus.PENDING, 30, "fixture-order", "CREATED", null, null,
    )

    private fun verifyNoMutations() {
        coVerify(exactly = 0) { orders.checkout(any(), any(), any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) {
            payments.initialize(any())
            payments.initializeRazorpay(any())
            payments.retry(any())
            payments.process(any(), any())
            payments.verifyRazorpay(any(), any(), any(), any())
        }
    }
}
