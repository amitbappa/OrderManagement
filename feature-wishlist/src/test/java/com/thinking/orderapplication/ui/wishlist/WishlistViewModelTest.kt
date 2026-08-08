package com.thinking.orderapplication.ui.wishlist

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.Wishlist
import com.thinking.orderapplication.domain.model.WishlistItem
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.repository.WishlistRepository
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class WishlistViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: WishlistRepository = mockk()
    private val cartRepository: CartRepository = mockk()
    private val sharedState = MutableStateFlow<Wishlist?>(null)

    @Test
    fun `initial load succeeds and empty response is not an error`() = runTest {
        every { repository.wishlist } returns sharedState
        coEvery { repository.getWishlist() } returns ApiResult.Success(wishlist())
        val viewModel = WishlistViewModel(repository, cartRepository)
        assertTrue(viewModel.uiState.value.isLoading)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(wishlist(), viewModel.uiState.value.wishlist)

        coEvery { repository.getWishlist() } returns ApiResult.Success(emptyWishlist())
        viewModel.loadWishlist(refresh = true)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.wishlist?.items?.isEmpty() == true)
    }

    @Test
    fun `load error retries successfully`() = runTest {
        every { repository.wishlist } returns sharedState
        coEvery { repository.getWishlist() } returnsMany listOf(
            ApiResult.Error("Unable to reach the server."),
            ApiResult.Success(wishlist()),
        )
        val viewModel = WishlistViewModel(repository, cartRepository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Unable to reach the server.", viewModel.uiState.value.errorMessage)

        viewModel.loadWishlist()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(wishlist(), viewModel.uiState.value.wishlist)
    }

    @Test
    fun `remove exposes item loading prevents duplicates and produces empty state`() = runTest {
        every { repository.wishlist } returns sharedState
        coEvery { repository.getWishlist() } returns ApiResult.Success(wishlist())
        val release = CompletableDeferred<Unit>()
        coEvery { repository.removeProduct(5) } coAnswers {
            release.await()
            ApiResult.Success(emptyWishlist())
        }
        val viewModel = WishlistViewModel(repository, cartRepository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.removeProduct(5)
        viewModel.removeProduct(5)
        runCurrent()
        assertEquals(5L, viewModel.uiState.value.removingProductId)
        coVerify(exactly = 1) { repository.removeProduct(5) }
        release.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.wishlist?.items?.isEmpty() == true)
    }

    @Test
    fun `remove failure preserves the visible wishlist`() = runTest {
        every { repository.wishlist } returns sharedState
        coEvery { repository.getWishlist() } returns ApiResult.Success(wishlist())
        coEvery { repository.removeProduct(5) } returns ApiResult.Error("Unable to remove")
        val viewModel = WishlistViewModel(repository, cartRepository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.removeProduct(5)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(wishlist(), viewModel.uiState.value.wishlist)
        assertEquals("Unable to remove", viewModel.uiState.value.errorMessage)
        assertEquals(null, viewModel.uiState.value.removingProductId)
    }

    @Test
    fun `duplicate add error is represented by product wishlist state`() = runTest {
        every { repository.wishlist } returns sharedState
        coEvery { repository.getWishlist() } returns ApiResult.Success(emptyWishlist())
        coEvery { repository.addProduct(5) } returns
            ApiResult.Error("Product is already in the wishlist", 409)
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggle()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(
            "Product is already in the wishlist",
            viewModel.uiState.value.errorMessage,
        )
    }

    @Test
    fun `product wishlist add uses its saved Product ID`() = runTest {
        every { repository.wishlist } returns sharedState
        coEvery { repository.getWishlist() } returns ApiResult.Success(emptyWishlist())
        coEvery { repository.addProduct(5) } returns ApiResult.Success(wishlist())
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggle()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isWishlisted)
        coVerify(exactly = 1) { repository.addProduct(5) }
    }

    @Test
    fun `product wishlist prevents duplicate toggle requests`() = runTest {
        every { repository.wishlist } returns sharedState
        coEvery { repository.getWishlist() } returns ApiResult.Success(emptyWishlist())
        val release = CompletableDeferred<Unit>()
        coEvery { repository.addProduct(5) } coAnswers {
            release.await()
            ApiResult.Success(wishlist())
        }
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggle()
        viewModel.toggle()
        runCurrent()
        coVerify(exactly = 1) { repository.addProduct(5) }

        release.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isWishlisted)
    }

    @Test
    fun `product wishlist remove uses its saved Product ID`() = runTest {
        sharedState.value = wishlist()
        every { repository.wishlist } returns sharedState
        coEvery { repository.removeProduct(5) } returns ApiResult.Success(emptyWishlist())
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggle()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isWishlisted)
        coVerify(exactly = 1) { repository.removeProduct(5) }
    }

    @Test
    fun `product wishlist failure stays local and preserves wishlist state`() = runTest {
        sharedState.value = wishlist()
        every { repository.wishlist } returns sharedState
        coEvery { repository.removeProduct(5) } returns ApiResult.Error("Offline")
        val viewModel = ProductWishlistViewModel(savedState(), repository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggle()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isWishlisted)
        assertEquals("Offline", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `product details observes shared repository synchronization`() = runTest {
        every { repository.wishlist } returns sharedState
        coEvery { repository.getWishlist() } returns ApiResult.Success(emptyWishlist())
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
        every { repository.wishlist } returns sharedState
        coEvery { repository.getWishlist() } returns ApiResult.Success(wishlist())
        coEvery { cartRepository.addToCart(5, 1) } returns ApiResult.Success(
            Cart(null, emptyList(), BigDecimal("55000.00")),
        )
        val viewModel = WishlistViewModel(repository, cartRepository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.addToCart(5)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Added to cart.", viewModel.uiState.value.successMessage)
        assertEquals(1, viewModel.uiState.value.wishlist?.items?.size)
        coVerify(exactly = 1) { cartRepository.addToCart(5, 1) }
        coVerify(exactly = 0) { repository.removeProduct(any()) }
    }

    private fun savedState() = androidx.lifecycle.SavedStateHandle(
        mapOf(ProductWishlistViewModel.PRODUCT_ID_KEY to 5L),
    )

    private fun wishlist() = Wishlist(
        1,
        2,
        listOf(
            WishlistItem(
                4,
                5,
                "Laptop",
                "16GB RAM laptop",
                BigDecimal("55000.00"),
                10,
                true,
                true,
                "2026-07-30T16:30:00",
            ),
        ),
        1,
    )

    private fun emptyWishlist() = Wishlist(1, 2, emptyList(), 0)
}
