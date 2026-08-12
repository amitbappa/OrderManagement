package com.thinking.orderapplication.ui.product.list

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.repository.ProductRepository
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
class ProductListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: ProductRepository = mockk()

    @Test
    fun `initial state is loading`() = runTest {
        coEvery { repository.getProducts(OrderChannel.MARKET) } returns ApiResult.Success(emptyList())

        val viewModel = ProductListViewModel(repository)

        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `successful load exposes products`() = runTest {
        coEvery { repository.getProducts(OrderChannel.MARKET) } returns ApiResult.Success(listOf(product()))
        val viewModel = ProductListViewModel(repository)

        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf(product()), viewModel.uiState.value.products)
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `empty response exposes empty success state`() = runTest {
        coEvery { repository.getProducts(OrderChannel.MARKET) } returns ApiResult.Success(emptyList())
        val viewModel = ProductListViewModel(repository)

        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.products.isEmpty())
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `error load exposes retryable error`() = runTest {
        coEvery { repository.getProducts(OrderChannel.MARKET) } returns ApiResult.Error("Server unavailable", 500)
        val viewModel = ProductListViewModel(repository)

        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("Server unavailable", viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.products.isEmpty())
    }

    @Test
    fun `retry loads products again`() = runTest {
        coEvery { repository.getProducts(OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Error("Server unavailable", 500),
            ApiResult.Success(listOf(product())),
        )
        val viewModel = ProductListViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.loadProducts()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.products.size)
        assertEquals(null, viewModel.uiState.value.errorMessage)
        coVerify(exactly = 2) { repository.getProducts(OrderChannel.MARKET) }
    }

    private fun product() = Product(
        id = 10,
        name = "Keyboard",
        description = "Wireless mechanical keyboard",
        price = BigDecimal("4999.00"),
        stock = 20,
        createdAt = "2026-07-30T20:30:00",
        updatedAt = "2026-07-30T20:30:00",
        active = true,
    )
}
