package com.thinking.orderapplication.ui.product.details

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.ui.common.ApiResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class ProductDetailsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: ProductRepository = mockk()
    private val cartRepository: CartRepository = mockk()

    @Test
    fun `initial state is loading and product ID comes from saved state`() = runTest {
        coEvery { repository.getProduct(10) } returns ApiResult.Success(product())

        val viewModel = createViewModel()

        assertTrue(viewModel.uiState.value.isLoading)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { repository.getProduct(10) }
    }

    @Test
    fun `successful load exposes product`() = runTest {
        coEvery { repository.getProduct(10) } returns ApiResult.Success(product())
        val viewModel = createViewModel()

        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(product(), viewModel.uiState.value.product)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `product not found exposes error`() = runTest {
        coEvery { repository.getProduct(10) } returns
            ApiResult.Error("Product not found", 404)
        val viewModel = createViewModel()

        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.product)
        assertEquals("Product not found", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `retry reloads same product ID`() = runTest {
        coEvery { repository.getProduct(10) } returnsMany listOf(
            ApiResult.Error("Something went wrong", 500),
            ApiResult.Success(product()),
        )
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.loadProduct()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(product(), viewModel.uiState.value.product)
        assertNull(viewModel.uiState.value.errorMessage)
        coVerify(exactly = 2) { repository.getProduct(10) }
    }

    @Test
    fun `add to cart uses selected product and quantity`() = runTest {
        coEvery { repository.getProduct(10) } returns ApiResult.Success(product())
        coEvery { cartRepository.addToCart(10, 2) } returns ApiResult.Success(
            com.thinking.orderapplication.domain.model.Cart(
                id = 2,
                items = emptyList(),
                totalAmount = BigDecimal.ZERO,
            ),
        )
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.increaseQuantity()

        viewModel.addToCart()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Added to cart.", viewModel.uiState.value.addToCartMessage)
        assertFalse(viewModel.uiState.value.isAddingToCart)
        coVerify(exactly = 1) { cartRepository.addToCart(10, 2) }
    }

    @Test
    fun `add to cart backend error is shown`() = runTest {
        coEvery { repository.getProduct(10) } returns ApiResult.Success(product())
        coEvery { cartRepository.addToCart(10, 1) } returns
            ApiResult.Error("Not enough stock for Keyboard", 409)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.addToCart()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(
            "Not enough stock for Keyboard",
            viewModel.uiState.value.addToCartError,
        )
        assertFalse(viewModel.uiState.value.isAddingToCart)
    }

    private fun createViewModel() = ProductDetailsViewModel(
        savedStateHandle = SavedStateHandle(
            mapOf(ProductDetailsViewModel.PRODUCT_ID_KEY to 10L),
        ),
        productRepository = repository,
        cartRepository = cartRepository,
    )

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
