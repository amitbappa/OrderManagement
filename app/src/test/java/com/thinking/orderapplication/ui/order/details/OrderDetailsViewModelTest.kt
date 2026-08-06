package com.thinking.orderapplication.ui.order.details

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderItem
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.PaymentRepository
import com.thinking.orderapplication.domain.model.OrderStatusHistoryEntry
import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.common.ApiResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

    private val repository: OrderRepository = mockk()
    private val paymentRepository: PaymentRepository = mockk()

    @Test
    fun `details loading becomes success`() = runTest {
        coEvery { repository.getOrderDetails(7) } returns ApiResult.Success(order())

        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isLoading)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(order(), viewModel.uiState.value.order)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `not found and forbidden states retain HTTP status`() = runTest {
        listOf(404, 403).forEach { status ->
            coEvery { repository.getOrderDetails(7) } returns
                ApiResult.Error("Safe error", status)
            val viewModel = createViewModel()
            mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(status, viewModel.uiState.value.statusCode)
            assertEquals("Safe error", viewModel.uiState.value.errorMessage)
        }
    }

    @Test
    fun `network error can be retried`() = runTest {
        coEvery { repository.getOrderDetails(7) } returnsMany listOf(
            ApiResult.Error("Unable to reach the server."),
            ApiResult.Success(order()),
        )
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Unable to reach the server.", viewModel.uiState.value.errorMessage)

        viewModel.loadOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(order(), viewModel.uiState.value.order)
        coVerify(exactly = 2) { repository.getOrderDetails(7) }
    }

    private fun createViewModel(): OrderDetailsViewModel {
        coEvery { repository.getOrderHistory(7) } returns ApiResult.Success(emptyList())
        coEvery { repository.getTracking(7) } returns ApiResult.Error("Tracking unavailable", 404)
        coEvery { paymentRepository.getForOrder(7) } returns ApiResult.Error("Payment not found", 404)
        return OrderDetailsViewModel(
            SavedStateHandle(mapOf(OrderDetailsViewModel.ORDER_ID_KEY to 7L)),
            repository,
            paymentRepository,
        )
    }

    private fun order() = Order(
        7,
        "ORD-123",
        "CREATED",
        BigDecimal("40.00"),
        "2026-07-30T20:30:00",
        listOf(OrderItem("Keyboard", 2, BigDecimal("20.00"))),
    )
}
