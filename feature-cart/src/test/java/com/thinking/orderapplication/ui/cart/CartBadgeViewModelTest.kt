package com.thinking.orderapplication.ui.cart

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.CartItem
import com.thinking.orderapplication.domain.repository.CartRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CartBadgeViewModelTest {
    @get:Rule
    val dispatcher = MainDispatcherRule()

    @Test
    fun `signed-in refresh loads both customer cart channels`() = runTest {
        val repository = mockk<CartRepository>(relaxed = true)
        val empty = Cart(id = null, items = emptyList(), totalAmount = BigDecimal.ZERO)
        every { repository.cart(OrderChannel.FOOD) } returns MutableStateFlow(empty)
        every { repository.cart(OrderChannel.MARKET) } returns MutableStateFlow(empty)
        every { repository.totalItemCount } returns MutableStateFlow(0)
        coEvery { repository.getCart(any()) } returns ApiResult.Success(empty)
        val viewModel = CartBadgeViewModel(repository)

        viewModel.refresh()
        dispatcher.testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { repository.getCart(OrderChannel.FOOD) }
        coVerify(exactly = 1) { repository.getCart(OrderChannel.MARKET) }
    }

    @Test
    fun `preferred channel follows the non-empty shared cart state`() = runTest {
        val repository = mockk<CartRepository>()
        val food = MutableStateFlow<Cart?>(Cart(null, emptyList(), BigDecimal.ZERO))
        val market = MutableStateFlow<Cart?>(Cart(null, emptyList(), BigDecimal.ZERO))
        every { repository.cart(OrderChannel.FOOD) } returns food
        every { repository.cart(OrderChannel.MARKET) } returns market
        every { repository.totalItemCount } returns MutableStateFlow(0)

        val viewModel = CartBadgeViewModel(repository)
        market.value = Cart(
            id = 2,
            items = listOf(CartItem(1, 7, "Demo product", BigDecimal.TEN, 3, BigDecimal("30"))),
            totalAmount = BigDecimal("30"),
        )
        dispatcher.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(OrderChannel.MARKET, viewModel.preferredChannel.value)
    }
}
