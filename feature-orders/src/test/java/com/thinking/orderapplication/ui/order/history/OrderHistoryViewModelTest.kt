package com.thinking.orderapplication.ui.order.history

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.OrderTestAccount
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import com.thinking.orderapplication.domain.model.OrderPage
import com.thinking.orderapplication.domain.model.OrderSummary
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.common.ApiResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.config.OrderChannel

@OptIn(ExperimentalCoroutinesApi::class)
class OrderHistoryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val account = OrderTestAccount()
    private val repository: OrderRepository = mockk()

    @Test
    fun `unified filters query all food and market independently and persist selection`() = runTest {
        OrderFilter.entries.forEach { filter ->
            coEvery { repository.getMyOrders(filter.channel, 0, 20) } returns ApiResult.Success(page(orders = listOf(summary(orderChannel = filter.channel ?: OrderChannel.FOOD))))
        }
        val state = SavedStateHandle(mapOf(OrderHistoryViewModel.UNIFIED_ARGUMENT to true))
        val viewModel = viewModel(state)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        coVerify { repository.getMyOrders(null, 0, 20) }

        viewModel.selectFilter(OrderFilter.FOOD)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.selectFilter(OrderFilter.MARKET)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(OrderFilter.MARKET, viewModel.uiState.value.filter)
        assertEquals("MARKET", state.get<String>("orderFilter"))
        coVerify { repository.getMyOrders(OrderChannel.FOOD, 0, 20) }
        coVerify { repository.getMyOrders(OrderChannel.MARKET, 0, 20) }
    }

    @Test
    fun `unified order filter restores independently from commerce channel`() = runTest {
        coEvery { repository.getMyOrders(OrderChannel.FOOD, 0, 20) } returns ApiResult.Success(page())
        val viewModel = viewModel(SavedStateHandle(mapOf(
            OrderHistoryViewModel.UNIFIED_ARGUMENT to true,
            "orderFilter" to "FOOD",
            "orderRouteSessionGeneration" to account.generation!!.id,
        )))
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(OrderFilter.FOOD, viewModel.uiState.value.filter)
    }

    @Test
    fun `initial loading becomes successful history`() = runTest {
        coEvery { repository.getMyOrders(com.thinking.orderapplication.config.OrderChannel.MARKET, 0, 20) } returns ApiResult.Success(page())

        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.isLoading)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(summary()), viewModel.uiState.value.orders)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `multiple active orders remain together in the Orders list`() = runTest {
        val active = listOf(
            summary(id = 7, number = "ORD-123"),
            summary(id = 8, number = "ORD-456"),
        )
        coEvery { repository.getMyOrders(null, 0, 20) } returns ApiResult.Success(page(orders = active))

        val viewModel = viewModel(
            SavedStateHandle(mapOf(OrderHistoryViewModel.UNIFIED_ARGUMENT to true)),
        )
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(7L, 8L), viewModel.uiState.value.orders.map { it.id })
    }

    @Test
    fun `empty backend page becomes empty history state`() = runTest {
        coEvery { repository.getMyOrders(com.thinking.orderapplication.config.OrderChannel.MARKET, 0, 20) } returns
            ApiResult.Success(page(orders = emptyList(), isLast = true))

        val viewModel = viewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.orders.isEmpty())
        assertTrue(viewModel.uiState.value.isLastPage)
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `history error and retry are represented`() = runTest {
        coEvery { repository.getMyOrders(com.thinking.orderapplication.config.OrderChannel.MARKET, 0, 20) } returnsMany listOf(
            ApiResult.Error("Unable to reach the server."),
            ApiResult.Success(page()),
        )
        val viewModel = viewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Unable to reach the server.", viewModel.uiState.value.errorMessage)

        viewModel.retry()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(summary()), viewModel.uiState.value.orders)
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `refresh replaces existing orders`() = runTest {
        val replacement = summary(id = 9, number = "ORD-999")
        coEvery { repository.getMyOrders(com.thinking.orderapplication.config.OrderChannel.MARKET, 0, 20) } returnsMany listOf(
            ApiResult.Success(page()),
            ApiResult.Success(page(orders = listOf(replacement))),
        )
        val viewModel = viewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.refresh()
        assertTrue(viewModel.uiState.value.isRefreshing)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(replacement), viewModel.uiState.value.orders)
    }

    @Test
    fun `pagination appends and prevents duplicate page requests`() = runTest {
        coEvery { repository.getMyOrders(com.thinking.orderapplication.config.OrderChannel.MARKET, 0, 20) } returns
            ApiResult.Success(page(isLast = false))
        val releasePage = CompletableDeferred<Unit>()
        coEvery { repository.getMyOrders(com.thinking.orderapplication.config.OrderChannel.MARKET, 1, 20) } coAnswers {
            releasePage.await()
            ApiResult.Success(
                page(
                    orders = listOf(summary(8, "ORD-456")),
                    pageNumber = 1,
                    isLast = true,
                ),
            )
        }
        val viewModel = viewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.loadNextPage()
        viewModel.loadNextPage()
        runCurrent()

        assertTrue(viewModel.uiState.value.isLoadingMore)
        assertFalse(viewModel.uiState.value.canLoadMore)
        viewModel.refresh()
        viewModel.retry()
        coVerify(exactly = 1) { repository.getMyOrders(com.thinking.orderapplication.config.OrderChannel.MARKET, 1, 20) }
        releasePage.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(7L, 8L), viewModel.uiState.value.orders.map { it.id })
        coVerify(exactly = 1) { repository.getMyOrders(OrderChannel.MARKET, 0, 20) }
    }

    @Test
    fun `retired page cannot replace a new filter or leave account data after logout`() = runTest {
        val gate = CompletableDeferred<Unit>()
        coEvery { repository.getMyOrders(null, 0, 20) } returns ApiResult.Success(page(isLast = false))
        coEvery { repository.getMyOrders(null, 1, 20) } coAnswers {
            withContext(NonCancellable) { gate.await() }
            ApiResult.Success(page(listOf(summary(99)), 1))
        }
        coEvery { repository.getMyOrders(OrderChannel.FOOD, 0, 20) } returns ApiResult.Success(page(listOf(summary(11, orderChannel = OrderChannel.FOOD))))
        val viewModel = viewModel(SavedStateHandle(mapOf(OrderHistoryViewModel.UNIFIED_ARGUMENT to true)))
        runCurrent()
        viewModel.loadNextPage()
        runCurrent()
        viewModel.selectFilter(OrderFilter.FOOD)
        runCurrent()
        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf(11L), viewModel.uiState.value.orders.map { it.id })
        account.replace(null)
        assertTrue(viewModel.uiState.value.orders.isEmpty())
    }

    @Test
    fun `append stays disabled through refresh and failure restores the previous page cursor`() = runTest {
        val refresh = CompletableDeferred<ApiResult<OrderPage>>()
        var count = 0
        coEvery { repository.getMyOrders(OrderChannel.MARKET, 0, 20) } coAnswers {
            if (count++ == 0) ApiResult.Success(page(isLast = false)) else refresh.await()
        }
        coEvery { repository.getMyOrders(OrderChannel.MARKET, 1, 20) } returnsMany listOf(
            ApiResult.Error("Page temporarily unavailable."),
            ApiResult.Success(page(listOf(summary(8, "ORD-456")), 1)),
        )
        val model = viewModel()
        runCurrent()
        model.refresh()
        model.loadNextPage()
        runCurrent()
        assertTrue(model.uiState.value.isRequestActive)
        assertFalse(model.uiState.value.canLoadMore)
        coVerify(exactly = 0) { repository.getMyOrders(OrderChannel.MARKET, 1, 20) }

        refresh.complete(ApiResult.Error("Refresh temporarily unavailable."))
        runCurrent()
        assertTrue(model.uiState.value.canLoadMore)
        assertEquals(1, model.uiState.value.nextPage)
        model.loadNextPage()
        runCurrent()
        assertEquals("Page temporarily unavailable.", model.uiState.value.errorMessage)
        assertTrue(model.uiState.value.canLoadMore)
        model.loadNextPage()
        runCurrent()
        assertEquals(listOf(7L, 8L), model.uiState.value.orders.map { it.id })
        assertFalse(model.uiState.value.canLoadMore)
    }

    @Test
    fun `owned process state rehydrates saved page depth and resolves exact anchor by order id`() = runTest {
        val filter = OrderFilter.FOOD
        val first = summary(id = 7, orderChannel = OrderChannel.FOOD)
        val last = summary(id = 8, orderChannel = OrderChannel.FOOD)
        coEvery { repository.getMyOrders(filter.channel, 0, 20) } returns
            ApiResult.Success(page(listOf(first), isLast = false))
        coEvery { repository.getMyOrders(filter.channel, 1, 20) } returns
            ApiResult.Success(page(listOf(first, last), pageNumber = 1))
        val anchor = OrderHistoryScrollAnchor(last.id, 1, 53, 720, 1f, 2)
        val handle = SavedStateHandle(mapOf(
            OrderHistoryViewModel.UNIFIED_ARGUMENT to true,
            "orderRouteSessionGeneration" to account.generation!!.id,
            "orderFilter" to filter.name,
            "orderHistoryScrollAnchor" to anchor.save(),
        ))
        val model = viewModel(handle)
        runCurrent()

        assertEquals(filter, model.uiState.value.filter)
        assertEquals(listOf(first, last), model.uiState.value.orders)
        assertEquals(anchor, model.scrollAnchor(filter))
        assertEquals(1 to 53, model.scrollAnchor(filter)!!.target(model.uiState.value.orders, 720, 1f))
        assertEquals(0 to 53, anchor.target(listOf(last, first), 720, 1f))
        assertEquals(1 to 0, anchor.target(listOf(first, last), 630, 2f))
        assertEquals(0 to 0, anchor.target(listOf(first), 720, 1f))
        assertEquals(null, model.scrollAnchor(OrderFilter.MARKET))
        coVerify(exactly = 1) { repository.getMyOrders(filter.channel, 1, 20) }
    }

    @Test
    fun `same bearer replacement clears saved position and rejects obsolete restored route and navigation`() = runTest {
        val order = summary()
        val anchor = OrderHistoryScrollAnchor(order.id, 0, 25, 720, 1f, 1)
        val handle = SavedStateHandle()
        coEvery { repository.getMyOrders(OrderChannel.MARKET, 0, 20) } returns ApiResult.Success(page())
        val model = viewModel(handle)
        runCurrent()
        model.saveScrollAnchor(OrderFilter.MARKET, anchor)
        assertEquals(anchor, model.scrollAnchor(OrderFilter.MARKET))
        val processState = SavedStateHandle(handle.keys().associateWith { handle.get<Any>(it) })

        var opened = false
        model.openOrder(order, OrderFilter.MARKET, anchor) { opened = true }
        account.replace()
        runCurrent()
        assertFalse(opened)
        assertTrue(model.uiState.value.orders.isEmpty())
        assertFalse(handle.contains("orderHistoryScrollAnchor"))

        val stale = viewModel(processState)
        runCurrent()
        assertTrue(stale.uiState.value.orders.isEmpty())
        assertEquals(null, stale.scrollAnchor(OrderFilter.MARKET))
        coVerify(exactly = 1) { repository.getMyOrders(OrderChannel.MARKET, 0, 20) }
    }

    private fun viewModel(state: SavedStateHandle = SavedStateHandle()) =
        OrderHistoryViewModel(repository, state, accountSession = account, registry = account.registry)

    private fun page(
        orders: List<OrderSummary> = listOf(summary()),
        pageNumber: Int = 0,
        isLast: Boolean = true,
    ) = OrderPage(orders, pageNumber, pageNumber + 1, orders.size.toLong(), isLast)

    private fun summary(id: Long = 7, number: String = "ORD-123", orderChannel: OrderChannel = OrderChannel.MARKET) = OrderSummary(
        id,
        number,
        "CREATED",
        BigDecimal("40.00"),
        "2026-07-30T20:30:00",
        orderChannel = orderChannel,
    )
}
