package com.thinking.orderapplication.ui.order.details

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.OrderTestAccount
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.model.Payment
import com.thinking.orderapplication.domain.model.ShipmentTracking
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderItem
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.PaymentRepository
import com.thinking.orderapplication.domain.repository.SupportRepository
import com.thinking.orderapplication.domain.model.SupportCase
import com.thinking.orderapplication.domain.model.SupportIssueStatus
import com.thinking.orderapplication.domain.model.SupportIssueType
import com.thinking.orderapplication.domain.model.OrderStatusHistoryEntry
import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.StoreFulfillmentStatus
import com.thinking.orderapplication.domain.common.ApiResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class OrderDetailsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val account = OrderTestAccount()
    private val repository: OrderRepository = mockk()
    private val paymentRepository: PaymentRepository = mockk()
    private val supportRepository: SupportRepository = mockk()

    @Test
    fun `details loading becomes success`() = runTest {
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returns ApiResult.Success(order())

        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isLoading)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(order(), viewModel.uiState.value.order)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `not found and forbidden states retain HTTP status`() = runTest {
        listOf(404, 403).forEach { status ->
            coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returns
                ApiResult.Error("Safe error", status)
            val viewModel = createViewModel()
            mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(status, viewModel.uiState.value.statusCode)
            assertEquals("Safe error", viewModel.uiState.value.errorMessage)
        }
    }

    @Test
    fun `network error can be retried`() = runTest {
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Error("Unable to reach the server."),
            ApiResult.Success(order()),
        )
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Unable to reach the server.", viewModel.uiState.value.errorMessage)

        viewModel.loadOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(order(), viewModel.uiState.value.order)
        coVerify(exactly = 2) { repository.getOrderDetails(7, OrderChannel.MARKET) }
    }

    @Test
    fun `refresh tracking also refreshes order and fulfillment state`() = runTest {
        val delivered = order().copy(
            status = "DELIVERED",
            mappedStatus = OrderStatus.DELIVERED,
            storeFulfillmentStatus = StoreFulfillmentStatus.READY_FOR_PICKUP,
        )
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(order()),
            ApiResult.Success(delivered),
        )
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.refreshTracking()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(delivered, viewModel.uiState.value.order)
        coVerify(exactly = 2) { repository.getOrderDetails(7, OrderChannel.MARKET) }
    }

    @Test
    fun `related backend history and tracking are represented`() = runTest {
        val history = listOf(OrderStatusHistoryEntry(OrderStatus.CONFIRMED, "CONFIRMED", "2026-07-30T21:00:00"))
        val tracking = com.thinking.orderapplication.domain.model.ShipmentTracking(2, 7, "TRACK-7", "Carrier", null, null)
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returns ApiResult.Success(order())
        coEvery { repository.getOrderHistory(7, OrderChannel.MARKET) } returns ApiResult.Success(history)
        coEvery { repository.getTracking(7, OrderChannel.MARKET) } returns ApiResult.Success(tracking)
        coEvery { paymentRepository.getForOrder(7) } returns ApiResult.Error("Payment not found", 404)

        val viewModel = OrderDetailsViewModel(
            SavedStateHandle(mapOf(OrderDetailsViewModel.ORDER_ID_KEY to 7L)),
            repository,
            paymentRepository,
            accountSession = account, registry = account.registry,
        )
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(history, viewModel.uiState.value.history)
        assertEquals(tracking, viewModel.uiState.value.tracking)
    }

    @Test
    fun `cancellation waits for backend prevents duplicates and preserves Order on failure`() = runTest {
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returns ApiResult.Success(order())
        val release = CompletableDeferred<Unit>()
        coEvery { repository.cancelOrder(7, OrderChannel.MARKET) } coAnswers {
            release.await()
            ApiResult.Error("Cancellation failed", 409)
        }
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelOrder()
        viewModel.cancelOrder()
        runCurrent()
        assertTrue(viewModel.uiState.value.isCancelling)
        assertEquals(order(), viewModel.uiState.value.order)
        coVerify(exactly = 1) { repository.cancelOrder(7, OrderChannel.MARKET) }

        release.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(order(), viewModel.uiState.value.order)
        assertEquals("Cancellation failed", viewModel.uiState.value.operationMessage)
    }

    @Test
    fun `successful cancellation replaces Order and delivered Order never calls backend`() = runTest {
        val cancelled = order().copy(status = "CANCELLED", mappedStatus = OrderStatus.CANCELLED)
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returns ApiResult.Success(order())
        coEvery { repository.cancelOrder(7, OrderChannel.MARKET) } returns ApiResult.Success(cancelled)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cancelOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(cancelled, viewModel.uiState.value.order)

        val delivered = order().copy(status = "DELIVERED", mappedStatus = OrderStatus.DELIVERED)
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returns ApiResult.Success(delivered)
        val terminal = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        terminal.cancelOrder()
        coVerify(exactly = 1) { repository.cancelOrder(7, OrderChannel.MARKET) }
    }

    @Test
    fun `store-accepted order cannot be cancelled from customer UI`() = runTest {
        val preparing = order().copy(storeFulfillmentStatus = StoreFulfillmentStatus.PREPARING)
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returns ApiResult.Success(preparing)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelOrder()

        coVerify(exactly = 0) { repository.cancelOrder(7, OrderChannel.MARKET) }
        assertEquals(preparing, viewModel.uiState.value.order)
    }

    @Test
    fun `support cases load and issue submission uses backend authority`() = runTest {
        val eligible = order().copy(status = "CONFIRMED", mappedStatus = OrderStatus.CONFIRMED)
        val issue = SupportCase(11, "SUP-2026-ONE", 7, null, null, SupportIssueType.OTHER,
            SupportIssueStatus.OPEN, "Need help", null, "INR", null, null, null, emptyList())
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returns ApiResult.Success(eligible)
        coEvery { repository.getOrderHistory(7, OrderChannel.MARKET) } returns ApiResult.Success(emptyList())
        coEvery { repository.getTracking(7, OrderChannel.MARKET) } returns ApiResult.Error("Unavailable", 404)
        coEvery { paymentRepository.getForOrder(7) } returns ApiResult.Error("Missing", 404)
        coEvery { supportRepository.forOrder(7) } returnsMany listOf(ApiResult.Success(emptyList()), ApiResult.Success(listOf(issue)))
        coEvery { supportRepository.create(7, SupportIssueType.OTHER, null, "Need help", null) } returns ApiResult.Success(issue)
        val viewModel = OrderDetailsViewModel(SavedStateHandle(mapOf(OrderDetailsViewModel.ORDER_ID_KEY to 7L)), repository, paymentRepository, supportRepository, accountSession = account, registry = account.registry)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.reportIssue(SupportIssueType.OTHER, null, "Need help", null)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(issue), viewModel.uiState.value.supportCases)
        assertEquals("Support case SUP-2026-ONE submitted.", viewModel.uiState.value.supportMessage)
        coVerify(exactly = 1) { supportRepository.create(7, SupportIssueType.OTHER, null, "Need help", null) }
    }

    @Test
    fun `duplicate issue response is displayed safely`() = runTest {
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returns ApiResult.Success(order().copy(status="CONFIRMED",mappedStatus=OrderStatus.CONFIRMED))
        coEvery { repository.getOrderHistory(7, OrderChannel.MARKET) } returns ApiResult.Success(emptyList())
        coEvery { repository.getTracking(7, OrderChannel.MARKET) } returns ApiResult.Error("Unavailable", 404)
        coEvery { paymentRepository.getForOrder(7) } returns ApiResult.Error("Missing", 404)
        coEvery { supportRepository.forOrder(7) } returns ApiResult.Success(emptyList())
        coEvery { supportRepository.create(7, SupportIssueType.MISSING_ITEM, 12, "Missing", BigDecimal("20")) } returns ApiResult.Error("An active issue already exists.", 409)
        val viewModel = OrderDetailsViewModel(SavedStateHandle(mapOf(OrderDetailsViewModel.ORDER_ID_KEY to 7L)), repository, paymentRepository, supportRepository, accountSession = account, registry = account.registry)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.reportIssue(SupportIssueType.MISSING_ITEM, 12, "Missing", BigDecimal("20"))
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("An active issue already exists.", viewModel.uiState.value.supportMessage)
    }

    @Test
    fun `request retained across account replacement cannot publish old Order`() = runTest {
        val gate = CompletableDeferred<Unit>()
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } coAnswers {
            assertEquals(account.generation, currentCoroutineContext()[SessionGeneration])
            withContext(NonCancellable) { gate.await() }
            ApiResult.Success(order())
        }
        val viewModel = createViewModel()
        runCurrent()
        coVerify(exactly = 1) { repository.getOrderDetails(7, OrderChannel.MARKET) }
        val bearer = account.bearer
        val generation = account.generation
        account.replace(bearer)
        assertEquals(bearer, account.bearer)
        assertTrue(generation != account.generation)
        gate.complete(Unit)
        runCurrent()
        assertEquals(null, viewModel.uiState.value.order)
    }

    @Test
    fun `logout discards even a delayed failing tracking and clears displayed order`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val viewModel = createViewModel()
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returns ApiResult.Success(order())
        coEvery { repository.getTracking(7, OrderChannel.MARKET) } coAnswers {
            withContext(NonCancellable) { gate.await() }
            ApiResult.Error("Old account tracking failure", 503)
        }
        runCurrent()
        assertEquals(order(), viewModel.uiState.value.order)
        account.replace(null)
        gate.complete(Unit)
        runCurrent()
        assertEquals(OrderDetailsUiState(), viewModel.uiState.value)
        coVerify(exactly = 0) { paymentRepository.getForOrder(7) }
    }

    @Test
    fun `wrong order channel tracking and payment identities cannot populate a route`() = runTest {
        val viewModel = createViewModel()
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(order().copy(id = 9)),
            ApiResult.Success(order().copy(orderChannel = OrderChannel.FOOD)),
            ApiResult.Success(order()),
        )
        coEvery { repository.getTracking(7, OrderChannel.MARKET) } returns ApiResult.Success(
            ShipmentTracking(21, 9, "OTHER", "Carrier", null, null),
        )
        val payment = mockk<Payment> { io.mockk.every { orderId } returns 9 }
        coEvery { paymentRepository.getForOrder(7) } returns ApiResult.Success(payment)
        runCurrent()
        assertEquals(404, viewModel.uiState.value.statusCode)
        viewModel.loadOrder()
        runCurrent()
        assertEquals(404, viewModel.uiState.value.statusCode)
        viewModel.loadOrder()
        runCurrent()
        assertEquals(order(), viewModel.uiState.value.order)
        assertEquals(null, viewModel.uiState.value.tracking)
        assertEquals(null, viewModel.uiState.value.payment)
    }

    @Test
    fun `cancellation wins over a queued refresh and never repeats after replacement`() = runTest {
        val readGate = CompletableDeferred<Unit>()
        val cancelGate = CompletableDeferred<Unit>()
        val viewModel = createViewModel()
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } returns ApiResult.Success(order())
        runCurrent()
        coEvery { repository.getOrderDetails(7, OrderChannel.MARKET) } coAnswers {
            withContext(NonCancellable) { readGate.await() }
            ApiResult.Success(order())
        }
        coEvery { repository.cancelOrder(7, OrderChannel.MARKET) } coAnswers {
            assertEquals(account.generation, currentCoroutineContext()[SessionGeneration])
            withContext(NonCancellable) { cancelGate.await() }
            ApiResult.Success(order().copy(status = "CANCELLED", mappedStatus = OrderStatus.CANCELLED))
        }
        viewModel.refreshTracking()
        runCurrent()
        viewModel.cancelOrder()
        runCurrent()
        viewModel.cancelOrder()
        viewModel.refreshTracking()
        readGate.complete(Unit)
        runCurrent()
        assertTrue(viewModel.uiState.value.isCancelling)
        account.replace()
        cancelGate.complete(Unit)
        runCurrent()
        assertEquals(OrderDetailsUiState(), viewModel.uiState.value)
        coVerify(exactly = 1) { repository.cancelOrder(7, OrderChannel.MARKET) }
    }

    private fun createViewModel(): OrderDetailsViewModel {
        coEvery { repository.getOrderHistory(7, OrderChannel.MARKET) } returns ApiResult.Success(emptyList())
        coEvery { repository.getTracking(7, OrderChannel.MARKET) } returns ApiResult.Error("Tracking unavailable", 404)
        coEvery { paymentRepository.getForOrder(7) } returns ApiResult.Error("Payment not found", 404)
        return OrderDetailsViewModel(
            SavedStateHandle(mapOf(OrderDetailsViewModel.ORDER_ID_KEY to 7L)),
            repository,
            paymentRepository,
            accountSession = account, registry = account.registry,
        )
    }

    private fun order() = Order(
        7,
        "ORD-123",
        "CREATED",
        BigDecimal("40.00"),
        "2026-07-30T20:30:00",
        listOf(OrderItem("Keyboard", 2, BigDecimal("20.00"))),
        mappedStatus = OrderStatus.CREATED,
    )
}
