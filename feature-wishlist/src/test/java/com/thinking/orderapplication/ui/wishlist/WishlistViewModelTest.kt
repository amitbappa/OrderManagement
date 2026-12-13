package com.thinking.orderapplication.ui.wishlist

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.Wishlist
import com.thinking.orderapplication.domain.model.WishlistItem
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.repository.WishlistRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.common.ApiErrorKind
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import androidx.lifecycle.SavedStateHandle

@OptIn(ExperimentalCoroutinesApi::class)
class WishlistViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: WishlistRepository = mockk()
    private val cartRepository: CartRepository = mockk()
    private val sharedState = MutableStateFlow<Wishlist?>(null)

    @Test
    fun `unified all composes tagged channel results and removes duplicates`() = runTest {
        val food = wishlist(channel = OrderChannel.FOOD)
        val market = wishlist(channel = OrderChannel.MARKET)
        coEvery { repository.getWishlist(OrderChannel.FOOD) } returns ApiResult.Success(food.copy(items = food.items + food.items))
        coEvery { repository.getWishlist(OrderChannel.MARKET) } returns ApiResult.Success(market)
        val viewModel = WishlistViewModel(repository, cartRepository, unifiedState())
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(WishlistFilter.ALL, viewModel.uiState.value.filter)
        assertEquals(listOf(OrderChannel.FOOD, OrderChannel.MARKET), viewModel.uiState.value.wishlist?.items?.map { it.orderChannel }?.sortedBy { it.name })
        assertEquals(2, viewModel.uiState.value.wishlist?.totalItems)
    }

    @Test
    fun `unified all reports partial failure instead of incomplete data`() = runTest {
        coEvery { repository.getWishlist(OrderChannel.FOOD) } returns ApiResult.Success(wishlist(channel = OrderChannel.FOOD))
        coEvery { repository.getWishlist(OrderChannel.MARKET) } returns
            ApiResult.Error("Wishlist is unavailable on this connection.", 404, kind = ApiErrorKind.FEATURE_UNAVAILABLE)
        val viewModel = WishlistViewModel(repository, cartRepository, unifiedState())
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(null, viewModel.uiState.value.wishlist)
        assertEquals("Wishlist is unavailable on this connection.", viewModel.uiState.value.loadErrorMessage)
    }

    @Test
    fun `unavailable product wishlist blocks toggles until a successful refresh`() = runTest {
        every { repository.wishlist(OrderChannel.MARKET) } returns sharedState
        coEvery { repository.getWishlist(OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Error("Wishlist is unavailable on this connection.", 404, kind = ApiErrorKind.FEATURE_UNAVAILABLE),
            ApiResult.Success(emptyWishlist()),
        )
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertFalse(viewModel.uiState.value.isLoading)
        viewModel.toggle(null)
        coVerify(exactly = 0) { repository.addProduct(any(), any(), any()) }

        viewModel.refresh()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `unified rapid filter switching finishes on market and item channel controls cart`() = runTest {
        coEvery { repository.getWishlist(any()) } answers { ApiResult.Success(wishlist(channel = firstArg())) }
        coEvery { cartRepository.addToCart(OrderChannel.MARKET, 5, 1, 12) } returns ApiResult.Success(Cart(null, emptyList(), BigDecimal.ZERO))
        val state = unifiedState()
        val viewModel = WishlistViewModel(repository, cartRepository, state)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.selectFilter(WishlistFilter.FOOD)
        viewModel.selectFilter(WishlistFilter.MARKET)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(WishlistFilter.MARKET, viewModel.uiState.value.filter)
        assertEquals("MARKET", state.get<String>("wishlistFilter"))

        val item = wishlist(channel = OrderChannel.MARKET, selectedVariantId = 12).items.single()
        viewModel.addToCart(item)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        coVerify { cartRepository.addToCart(OrderChannel.MARKET, 5, 1, 12) }
    }

    @Test
    fun `a food removal response does not replace the market wishlist after a filter change`() = runTest {
        val food = wishlist(channel = OrderChannel.FOOD)
        val market = wishlist(channel = OrderChannel.MARKET)
        val removal = CompletableDeferred<ApiResult<Wishlist>>()
        coEvery { repository.getWishlist(OrderChannel.FOOD) } returns ApiResult.Success(food)
        coEvery { repository.getWishlist(OrderChannel.MARKET) } returns ApiResult.Success(market)
        coEvery { repository.removeProduct(OrderChannel.FOOD, 5) } coAnswers { removal.await() }
        val viewModel = WishlistViewModel(repository, cartRepository, unifiedState("FOOD"))
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.removeProduct(food.items.single())
        mainDispatcherRule.testDispatcher.scheduler.runCurrent()
        viewModel.selectFilter(WishlistFilter.MARKET)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        removal.complete(ApiResult.Success(emptyWishlist()))
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(market, viewModel.uiState.value.wishlist)
        assertEquals(null, viewModel.uiState.value.successMessage)
    }

    private fun unifiedState(filter: String? = null) = SavedStateHandle(buildMap<String, Any> {
        put(WishlistViewModel.UNIFIED_ARGUMENT, true)
        filter?.let { put("wishlistFilter", it) }
    })

    @Test
    fun `initial load succeeds and empty response is not an error`() = runTest {
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(wishlist())
        val viewModel = WishlistViewModel(repository, cartRepository)
        assertTrue(viewModel.uiState.value.isLoading)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(wishlist(), viewModel.uiState.value.wishlist)

        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(emptyWishlist())
        viewModel.loadWishlist(refresh = true)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.wishlist?.items?.isEmpty() == true)
    }

    @Test
    fun `load error retries successfully`() = runTest {
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Error("Unable to reach the server."),
            ApiResult.Success(wishlist()),
        )
        val viewModel = WishlistViewModel(repository, cartRepository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Unable to reach the server.", viewModel.uiState.value.loadErrorMessage)

        viewModel.loadWishlist()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(wishlist(), viewModel.uiState.value.wishlist)
        assertEquals(null, viewModel.uiState.value.loadErrorMessage)
    }

    @Test
    fun `failed refresh retains each snapshot and its error clears on a successful refresh`() = runTest {
        every { repository.wishlist(OrderChannel.MARKET) } returns sharedState
        val failure = ApiResult.Error(
            "Wishlist is unavailable on this connection.", 404, kind = ApiErrorKind.FEATURE_UNAVAILABLE,
        )
        for (snapshot in listOf(emptyWishlist(), wishlist())) {
            coEvery { repository.getWishlist(OrderChannel.MARKET) } returnsMany listOf(
                ApiResult.Success(snapshot), failure, ApiResult.Success(snapshot),
            )
            val viewModel = WishlistViewModel(repository, cartRepository)
            mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
            viewModel.loadWishlist(refresh = true)
            mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(snapshot, viewModel.uiState.value.wishlist)
            assertEquals(failure.message, viewModel.uiState.value.loadErrorMessage)
            assertEquals(null, viewModel.uiState.value.errorMessage)

            viewModel.loadWishlist(refresh = true)
            mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(snapshot, viewModel.uiState.value.wishlist)
            assertEquals(null, viewModel.uiState.value.loadErrorMessage)
        }
    }

    @Test
    fun `remove exposes item loading prevents duplicates and produces empty state`() = runTest {
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(wishlist())
        val release = CompletableDeferred<Unit>()
        coEvery { repository.removeProduct(OrderChannel.MARKET, 5) } coAnswers {
            release.await()
            ApiResult.Success(emptyWishlist())
        }
        val viewModel = WishlistViewModel(repository, cartRepository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.removeProduct(wishlist().items.single())
        viewModel.removeProduct(wishlist().items.single())
        runCurrent()
        assertEquals(OrderChannel.MARKET to 5L, viewModel.uiState.value.removingItem)
        coVerify(exactly = 1) { repository.removeProduct(OrderChannel.MARKET, 5) }
        release.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.wishlist?.items?.isEmpty() == true)
    }

    @Test
    fun `remove failure preserves the visible wishlist`() = runTest {
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(wishlist())
        coEvery { repository.removeProduct(OrderChannel.MARKET, 5) } returns ApiResult.Error("Unable to remove")
        val viewModel = WishlistViewModel(repository, cartRepository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.removeProduct(wishlist().items.single())
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(wishlist(), viewModel.uiState.value.wishlist)
        assertEquals("Unable to remove", viewModel.uiState.value.errorMessage)
        assertEquals(null, viewModel.uiState.value.removingItem)
    }

    @Test
    fun `duplicate add error is represented by product wishlist state`() = runTest {
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(emptyWishlist())
        coEvery { repository.addProduct(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, null) } returns
            ApiResult.Error("Product is already in the wishlist", 409)
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggle(null)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(
            "Product is already in the wishlist",
            viewModel.uiState.value.errorMessage,
        )
    }

    @Test
    fun `product wishlist add uses its saved Product ID`() = runTest {
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(emptyWishlist())
        coEvery { repository.addProduct(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, null) } returns ApiResult.Success(wishlist())
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggle(null)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isWishlisted)
        coVerify(exactly = 1) { repository.addProduct(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, null) }
    }

    @Test
    fun `product wishlist add forwards selected Large variant ID`() = runTest {
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(emptyWishlist())
        coEvery { repository.addProduct(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, 12) } returns ApiResult.Success(
            wishlist(selectedVariantId = 12, selectedVariantName = "Large"),
        )
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggle(12)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { repository.addProduct(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, 12) }
    }

    @Test
    fun `product wishlist prevents duplicate toggle requests`() = runTest {
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(emptyWishlist())
        val release = CompletableDeferred<Unit>()
        coEvery { repository.addProduct(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, null) } coAnswers {
            release.await()
            ApiResult.Success(wishlist())
        }
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggle(null)
        viewModel.toggle(null)
        runCurrent()
        coVerify(exactly = 1) { repository.addProduct(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, null) }

        release.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isWishlisted)
    }

    @Test
    fun `product wishlist remove uses its saved Product ID`() = runTest {
        sharedState.value = wishlist()
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.removeProduct(OrderChannel.MARKET, 5) } returns ApiResult.Success(emptyWishlist())
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggle(null)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isWishlisted)
        coVerify(exactly = 1) { repository.removeProduct(OrderChannel.MARKET, 5) }
    }

    @Test
    fun `product wishlist failure stays local and preserves wishlist state`() = runTest {
        sharedState.value = wishlist()
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.removeProduct(OrderChannel.MARKET, 5) } returns ApiResult.Error("Offline")
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggle(null)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isWishlisted)
        assertEquals("Offline", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `product details observes shared repository synchronization`() = runTest {
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(emptyWishlist())
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isWishlisted)

        sharedState.value = wishlist()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isWishlisted)

        sharedState.value = emptyWishlist()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isWishlisted)
    }

    @Test
    fun `add to cart reuses cart repository with quantity one and keeps wishlist`() = runTest {
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        val selectedWishlist = wishlist(selectedVariantId = 12, selectedVariantName = "Large")
        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(selectedWishlist)
        coEvery { cartRepository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, 1, 12) } returns ApiResult.Success(
            Cart(null, emptyList(), BigDecimal("55000.00")),
        )
        val viewModel = WishlistViewModel(repository, cartRepository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.addToCart(selectedWishlist.items.single())
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Added to cart.", viewModel.uiState.value.successMessage)
        assertEquals(1, viewModel.uiState.value.wishlist?.items?.size)
        coVerify(exactly = 1) { cartRepository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, 1, 12) }
        coVerify(exactly = 0) { repository.removeProduct(any(), any()) }
    }

    private fun savedState() = androidx.lifecycle.SavedStateHandle(
        mapOf(ProductWishlistViewModel.PRODUCT_ID_KEY to 5L),
    )

    @Test
    fun `out of stock selected variant does not call cart`() = runTest {
        val unavailable = wishlist(
            selectedVariantId = 13,
            selectedVariantName = "Extra Large",
            stock = 0,
            inStock = false,
        )
        every { repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns sharedState
        coEvery { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(unavailable)
        val viewModel = WishlistViewModel(repository, cartRepository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.addToCart(unavailable.items.single())

        coVerify(exactly = 0) { cartRepository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any(), any()) }
    }

    private fun wishlist(
        selectedVariantId: Long? = null,
        selectedVariantName: String? = null,
        stock: Int = 10,
        inStock: Boolean = true,
        channel: OrderChannel = OrderChannel.MARKET,
    ) = Wishlist(
        1,
        2,
        listOf(
            WishlistItem(
                4,
                5,
                "Laptop",
                "16GB RAM laptop",
                BigDecimal("55000.00"),
                stock,
                true,
                inStock,
                "2026-07-30T16:30:00",
                orderChannel = channel,
                selectedVariantId = selectedVariantId,
                selectedVariantName = selectedVariantName,
            ),
        ),
        1,
    )

    private fun emptyWishlist() = Wishlist(1, 2, emptyList(), 0)
}
