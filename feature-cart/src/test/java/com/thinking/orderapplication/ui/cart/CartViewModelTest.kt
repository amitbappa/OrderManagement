package com.thinking.orderapplication.ui.cart

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.CartItem
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.common.ApiResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class CartViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: CartRepository = mockk()

    @Before
    fun setUp() {
        every { repository.cart(any()) } returns MutableStateFlow(null)
    }

    @Test
    fun `initial state is loading`() = runTest {
        coEvery { repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(emptyCart())
        val viewModel = CartViewModel(repository)
        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `loaded state contains backend cart`() = runTest {
        coEvery { repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        val viewModel = CartViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(cart(), viewModel.uiState.value.cart)
    }

    @Test
    fun `empty cart remains successful loaded state`() = runTest {
        coEvery { repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(emptyCart())
        val viewModel = CartViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.cart?.items?.isEmpty() == true)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `load error exposes error state`() = runTest {
        coEvery { repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Error("Server unavailable", 500)
        val viewModel = CartViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Server unavailable", viewModel.uiState.value.errorMessage)
        assertNull(viewModel.uiState.value.cart)
    }

    @Test
    fun `quantity update exposes item loading then backend response`() = runTest {
        coEvery { repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        val releaseUpdate = CompletableDeferred<Unit>()
        coEvery { repository.updateQuantity(com.thinking.orderapplication.config.OrderChannel.MARKET, 4, 3) } coAnswers {
            releaseUpdate.await()
            ApiResult.Success(cart(quantity = 3, itemTotal = "60.00", cartTotal = "60.00"))
        }
        val viewModel = CartViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.updateQuantity(4, 3)
        runCurrent()
        assertEquals(4L, viewModel.uiState.value.updatingItemId)
        releaseUpdate.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.updatingItemId)
        assertEquals(3, viewModel.uiState.value.cart?.items?.single()?.quantity)
        assertEquals(BigDecimal("60.00"), viewModel.uiState.value.cart?.totalAmount)
    }

    @Test
    fun `failed update keeps confirmed cart and shows error`() = runTest {
        coEvery { repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        coEvery { repository.updateQuantity(com.thinking.orderapplication.config.OrderChannel.MARKET, 4, 8) } returns
            ApiResult.Error("Not enough stock for Keyboard", 409)
        val viewModel = CartViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.updateQuantity(4, 8)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.cart?.items?.single()?.quantity)
        assertEquals("Not enough stock for Keyboard", viewModel.uiState.value.operationMessage)
    }

    @Test
    fun `removal exposes item loading then empty backend response`() = runTest {
        coEvery { repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        val releaseRemoval = CompletableDeferred<Unit>()
        coEvery { repository.removeItem(com.thinking.orderapplication.config.OrderChannel.MARKET, 4) } coAnswers {
            releaseRemoval.await()
            ApiResult.Success(emptyCart(id = 2))
        }
        val viewModel = CartViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.removeItem(4)
        runCurrent()
        assertEquals(4L, viewModel.uiState.value.removingItemId)
        releaseRemoval.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.removingItemId)
        assertTrue(viewModel.uiState.value.cart?.items?.isEmpty() == true)
        coVerify(exactly = 1) { repository.removeItem(com.thinking.orderapplication.config.OrderChannel.MARKET, 4) }
    }

    @Test
    fun `clear Cart confirmation loads once and updates only after backend success`() = runTest {
        coEvery { repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        val releaseClear = CompletableDeferred<Unit>()
        coEvery { repository.clearCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } coAnswers {
            releaseClear.await()
            ApiResult.Success(emptyCart(id = 2))
        }
        val viewModel = CartViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.requestClearCart()
        assertTrue(viewModel.uiState.value.isClearConfirmationVisible)
        viewModel.confirmClearCart()
        viewModel.confirmClearCart()
        runCurrent()

        assertTrue(viewModel.uiState.value.isClearingCart)
        assertEquals(1, viewModel.uiState.value.cart?.items?.size)
        coVerify(exactly = 1) { repository.clearCart(com.thinking.orderapplication.config.OrderChannel.MARKET) }

        releaseClear.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.cart?.items?.isEmpty() == true)
        assertFalse(viewModel.uiState.value.isClearConfirmationVisible)
        assertFalse(viewModel.uiState.value.isClearingCart)
    }

    @Test
    fun `empty Cart ignores clear action`() = runTest {
        coEvery { repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(emptyCart())
        val viewModel = CartViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.requestClearCart()
        viewModel.confirmClearCart()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isClearConfirmationVisible)
        coVerify(exactly = 0) { repository.clearCart(com.thinking.orderapplication.config.OrderChannel.MARKET) }
    }

    @Test
    fun `clear failure preserves Cart and retry succeeds`() = runTest {
        coEvery { repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        coEvery { repository.clearCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Error("Unable to clear the cart.", 500),
            ApiResult.Success(emptyCart(id = 2)),
        )
        val viewModel = CartViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.requestClearCart()
        viewModel.confirmClearCart()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(cart(), viewModel.uiState.value.cart)
        assertEquals("Unable to clear the cart.", viewModel.uiState.value.clearCartErrorMessage)
        assertTrue(viewModel.uiState.value.isClearConfirmationVisible)

        viewModel.confirmClearCart()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.cart?.items?.isEmpty() == true)
        coVerify(exactly = 2) { repository.clearCart(com.thinking.orderapplication.config.OrderChannel.MARKET) }
    }

    @Test
    fun `clear confirmation can be cancelled without repository request`() = runTest {
        coEvery { repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        val viewModel = CartViewModel(repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.requestClearCart()
        viewModel.dismissClearCart()

        assertFalse(viewModel.uiState.value.isClearConfirmationVisible)
        coVerify(exactly = 0) { repository.clearCart(com.thinking.orderapplication.config.OrderChannel.MARKET) }
    }

    private fun cart(
        quantity: Int = 2,
        itemTotal: String = "40.00",
        cartTotal: String = "40.00",
    ) = Cart(
        id = 2,
        items = listOf(
            CartItem(
                id = 4,
                productId = 10,
                productName = "Keyboard",
                price = BigDecimal("20.00"),
                quantity = quantity,
                total = BigDecimal(itemTotal),
            ),
        ),
        totalAmount = BigDecimal(cartTotal),
    )

    private fun emptyCart(id: Long? = null) = Cart(
        id = id,
        items = emptyList(),
        totalAmount = BigDecimal.ZERO,
    )
}
