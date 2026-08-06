package com.thinking.orderapplication.ui.checkout

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.CartItem
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderItem
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.AddressRepository
import com.thinking.orderapplication.domain.model.Address
import kotlinx.coroutines.flow.MutableStateFlow
import io.mockk.every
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import com.thinking.orderapplication.domain.model.CheckoutPreview
import com.thinking.orderapplication.domain.model.OrderPriceBreakdown
import com.thinking.orderapplication.domain.model.StoreType

@OptIn(ExperimentalCoroutinesApi::class)
class CheckoutViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val cartRepository: CartRepository = mockk()
    private val orderRepository: OrderRepository = mockk()
    private val addressRepository: AddressRepository = mockk()
    private val addressFlow = MutableStateFlow(listOf(address()))

    @Test
    fun `initial state loads latest backend cart`() = runTest {
        coEvery { cartRepository.getCart() } returns ApiResult.Success(cart())
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isLoading)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(cart(), viewModel.uiState.value.cart)
        coVerify(exactly = 1) { cartRepository.getCart() }
    }

    @Test
    fun `empty cart prevents checkout`() = runTest {
        coEvery { cartRepository.getCart() } returns ApiResult.Success(emptyCart())
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()

        assertEquals("Your cart is empty.", viewModel.uiState.value.submissionError)
        coVerify(exactly = 0) { orderRepository.checkout(any()) }
    }

    @Test
    fun `submission exposes loading and prevents duplicate taps`() = runTest {
        coEvery { cartRepository.getCart() } returnsMany listOf(
            ApiResult.Success(cart()),
            ApiResult.Success(emptyCart()),
        )
        val releaseCheckout = CompletableDeferred<Unit>()
        coEvery { orderRepository.checkout(3) } coAnswers {
            releaseCheckout.await()
            ApiResult.Success(order())
        }
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()
        viewModel.placeOrder()
        runCurrent()

        assertTrue(viewModel.uiState.value.isPlacingOrder)
        coVerify(exactly = 1) { orderRepository.checkout(3) }
        releaseCheckout.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun `successful order stores response and refreshes cart`() = runTest {
        coEvery { cartRepository.getCart() } returnsMany listOf(
            ApiResult.Success(cart()),
            ApiResult.Success(emptyCart()),
        )
        coEvery { orderRepository.checkout(3) } returns ApiResult.Success(order())
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(order(), viewModel.uiState.value.createdOrder)
        assertTrue(viewModel.uiState.value.cart?.items?.isEmpty() == true)
        assertFalse(viewModel.uiState.value.isPlacingOrder)
        coVerify(exactly = 2) { cartRepository.getCart() }
    }

    @Test
    fun `stock conflict refreshes cart and shows error`() = runTest {
        val updatedCart = cart(quantity = 1, total = "20.00")
        coEvery { cartRepository.getCart() } returnsMany listOf(
            ApiResult.Success(cart()),
            ApiResult.Success(updatedCart),
        )
        coEvery { orderRepository.checkout(3) } returns
            ApiResult.Error("Not enough stock for Keyboard", 409)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(updatedCart, viewModel.uiState.value.cart)
        assertEquals(
            "Not enough stock for Keyboard",
            viewModel.uiState.value.submissionError,
        )
        assertNull(viewModel.uiState.value.createdOrder)
    }

    @Test
    fun `network checkout error keeps reviewed cart`() = runTest {
        coEvery { cartRepository.getCart() } returns ApiResult.Success(cart())
        coEvery { orderRepository.checkout(3) } returns
            ApiResult.Error("Unable to reach the server.", null)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(cart(), viewModel.uiState.value.cart)
        assertEquals("Unable to reach the server.", viewModel.uiState.value.submissionError)
        assertNull(viewModel.uiState.value.createdOrder)
        coVerify(exactly = 1) { cartRepository.getCart() }
    }

    private fun createViewModel(): CheckoutViewModel {
        every { addressRepository.addresses } returns addressFlow
        coEvery { addressRepository.getAddresses() } returns ApiResult.Success(listOf(address()))
        coEvery { orderRepository.preview(any(), any()) } returns ApiResult.Success(preview())
        return CheckoutViewModel(cartRepository, orderRepository, addressRepository)
    }

    private fun preview() = CheckoutPreview(
        "Store", StoreType.MARKET, emptyList(), null,
        OrderPriceBreakdown(BigDecimal("40.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal("40.00")),
        20, listOf("SANDBOX"),
    )

    private fun address() = Address(3, "Amit", "9999999999", "Street", null, "Pune", "MH", "411001", "India", "HOME", true, null, null)

    private fun cart(quantity: Int = 2, total: String = "40.00") = Cart(
        id = 2,
        items = listOf(
            CartItem(
                id = 4,
                productId = 10,
                productName = "Keyboard",
                price = BigDecimal("20.00"),
                quantity = quantity,
                total = BigDecimal(total),
            ),
        ),
        totalAmount = BigDecimal(total),
    )

    private fun emptyCart() = Cart(null, emptyList(), BigDecimal.ZERO)

    private fun order() = Order(
        id = 7,
        orderNumber = "ORD-123",
        status = "CREATED",
        totalAmount = BigDecimal("40.00"),
        createdAt = "2026-07-30T20:30:00",
        items = listOf(OrderItem("Keyboard", 2, BigDecimal("20.00"))),
    )
}
