package com.thinking.orderapplication.ui.order.history

import com.thinking.orderapplication.MainDispatcherRule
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

@OptIn(ExperimentalCoroutinesApi::class)
class OrderHistoryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: OrderRepository = mockk()

    @Test
    fun `initial loading becomes successful history`() = runTest {
        coEvery { repository.getMyOrders(0, 20) } returns ApiResult.Success(page())

        val viewModel = OrderHistoryViewModel(repository)
        assertTrue(viewModel.uiState.value.isLoading)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(summary()), viewModel.uiState.value.orders)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `empty backend page becomes empty history state`() = runTest {
        coEvery { repository.getMyOrders(0, 20) } returns
            ApiResult.Success(page(orders = emptyList(), isLast = true))

        val viewModel = OrderHistoryViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.orders.isEmpty())
        assertTrue(viewModel.uiState.value.isLastPage)
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `history error and retry are represented`() = runTest {
        coEvery { repository.getMyOrders(0, 20) } returnsMany listOf(
            ApiResult.Error("Unable to reach the server."),
            ApiResult.Success(page()),
        )
        val viewModel = OrderHistoryViewModel(repository)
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
        coEvery { repository.getMyOrders(0, 20) } returnsMany listOf(
            ApiResult.Success(page()),
            ApiResult.Success(page(orders = listOf(replacement))),
        )
        val viewModel = OrderHistoryViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.refresh()
        assertTrue(viewModel.uiState.value.isRefreshing)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(replacement), viewModel.uiState.value.orders)
    }

    @Test
    fun `pagination appends and prevents duplicate page requests`() = runTest {
        coEvery { repository.getMyOrders(0, 20) } returns
            ApiResult.Success(page(isLast = false))
        val releasePage = CompletableDeferred<Unit>()
        coEvery { repository.getMyOrders(1, 20) } coAnswers {
            releasePage.await()
            ApiResult.Success(
                page(
                    orders = listOf(summary(8, "ORD-456")),
                    pageNumber = 1,
                    isLast = true,
                ),
            )
        }
        val viewModel = OrderHistoryViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.loadNextPage()
        viewModel.loadNextPage()
        runCurrent()

        assertTrue(viewModel.uiState.value.isLoadingMore)
        coVerify(exactly = 1) { repository.getMyOrders(1, 20) }
        releasePage.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(7L, 8L), viewModel.uiState.value.orders.map { it.id })
    }

    private fun page(
        orders: List<OrderSummary> = listOf(summary()),
        pageNumber: Int = 0,
        isLast: Boolean = true,
    ) = OrderPage(orders, pageNumber, pageNumber + 1, orders.size.toLong(), isLast)

    private fun summary(id: Long = 7, number: String = "ORD-123") = OrderSummary(
        id,
        number,
        "CREATED",
        BigDecimal("40.00"),
        "2026-07-30T20:30:00",
    )
}
