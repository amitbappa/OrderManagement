package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.StoreRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.math.BigDecimal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MarketHomeDiscoveryViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val stores: StoreRepository = mockk()
    private val products: ProductRepository = mockk()
    private var generation = SessionGeneration("account-A")
    private val account = object : AccountSession {
        override suspend fun currentGeneration() = generation
        override suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean {
            if (this@MarketHomeDiscoveryViewModelTest.generation != generation) return false
            update()
            return true
        }
    }

    @Test fun `only active Market reads once and shelves preserve ordered trusted identities`() = runTest {
        val valid = store(2)
        coEvery { stores.getStores(OrderChannel.MARKET) } returns ApiResult.Success(listOf(
            valid, store(5), valid, store(8).copy(active = false), store(7).copy(orderChannel = OrderChannel.FOOD),
            store(9).copy(type = StoreType.RESTAURANT),
        ))
        coEvery { products.getProducts(OrderChannel.MARKET) } returns ApiResult.Success(
            listOf(product(100).copy(storeId = 999), product(101).copy(orderChannel = OrderChannel.FOOD),
                product(103).copy(active = false), product(44), product(44)) + (1L..30L).map(::product),
        )
        val vm = MarketHomeDiscoveryViewModel(stores, products, account)
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        coVerify(exactly = 0) { stores.getStores(any()); products.getProducts(any()) }
        vm.ensureLoaded(OrderChannel.MARKET)
        vm.ensureLoaded(OrderChannel.MARKET)
        advanceUntilIdle()
        assertEquals(listOf(2L, 5L), vm.state.value.visibleStores.map(Store::id))
        assertEquals(listOf(44L, 1L, 2L, 3L, 4L, 5L), vm.state.value.visibleProducts.map { it.first.id })
        assertTrue(vm.state.value.ready)
        assertEquals(MARKET_HOME_SHELF_LIMIT, vm.state.value.products!!.size)
        vm.ensureLoaded(OrderChannel.FOOD)
        vm.ensureLoaded(OrderChannel.MARKET)
        advanceUntilIdle()
        coVerify(exactly = 1) { stores.getStores(OrderChannel.MARKET) }
        coVerify(exactly = 1) { products.getProducts(OrderChannel.MARKET) }
        coVerify(exactly = 0) { stores.getStore(any(), any()); products.getStoreProducts(any(), any(), any(), any(), any()) }
    }

    @Test fun `partial success survives return and retry only reads failed product dataset`() = runTest {
        coEvery { stores.getStores(OrderChannel.MARKET) } returns ApiResult.Success(listOf(store(2)))
        coEvery { products.getProducts(OrderChannel.MARKET) } returnsMany listOf(ApiResult.Error("Offline"), ApiResult.Success(listOf(product(1))))
        val vm = MarketHomeDiscoveryViewModel(stores, products, account)
        vm.ensureLoaded(OrderChannel.MARKET)
        advanceUntilIdle()
        assertEquals("Offline", vm.state.value.productsError)
        assertEquals(2L, vm.state.value.visibleStores.single().id)
        vm.ensureLoaded(OrderChannel.FOOD)
        vm.ensureLoaded(OrderChannel.MARKET)
        advanceUntilIdle()
        coVerify(exactly = 1) { products.getProducts(OrderChannel.MARKET) }
        vm.retry()
        vm.retry()
        advanceUntilIdle()
        assertEquals(1L, vm.state.value.visibleProducts.single().first.id)
        assertNull(vm.state.value.productsError)
        coVerify(exactly = 1) { stores.getStores(OrderChannel.MARKET) }
        coVerify(exactly = 2) { products.getProducts(OrderChannel.MARKET) }
    }

    @Test fun `delayed old preview and account cannot replace the current dataset`() = runTest {
        val old = CompletableDeferred<ApiResult<List<Product>>>()
        var count = 0
        coEvery { stores.getStores(OrderChannel.MARKET) } returns ApiResult.Success(listOf(store(2)))
        coEvery { products.getProducts(OrderChannel.MARKET) } coAnswers {
            if (++count == 1) withContext(NonCancellable) { old.await() } else ApiResult.Success(listOf(product(42)))
        }
        val vm = MarketHomeDiscoveryViewModel(stores, products, account)
        vm.ensureLoaded(OrderChannel.MARKET)
        runCurrent()
        vm.ensureLoaded(OrderChannel.FOOD)
        generation = SessionGeneration("account-B")
        vm.ensureLoaded(OrderChannel.MARKET)
        runCurrent()
        old.complete(ApiResult.Success(listOf(product(2))))
        advanceUntilIdle()
        assertEquals(42L, vm.state.value.visibleProducts.single().first.id)
        coVerify(exactly = 2) { products.getProducts(OrderChannel.MARKET) }
    }

    @Test fun `new owner does not inherit the previous successful preview`() = runTest {
        coEvery { stores.getStores(OrderChannel.MARKET) } returnsMany listOf(ApiResult.Success(listOf(store(2))), ApiResult.Success(emptyList()))
        coEvery { products.getProducts(OrderChannel.MARKET) } returnsMany listOf(ApiResult.Success(listOf(product(1))), ApiResult.Success(emptyList()))
        val vm = MarketHomeDiscoveryViewModel(stores, products, account)
        vm.ensureLoaded(OrderChannel.MARKET)
        advanceUntilIdle()
        assertTrue(vm.state.value.visibleProducts.isNotEmpty())
        generation = SessionGeneration("account-B")
        vm.ensureLoaded(OrderChannel.MARKET)
        advanceUntilIdle()
        assertTrue(vm.state.value.ready)
        assertTrue(vm.state.value.visibleStores.isEmpty())
        assertTrue(vm.state.value.visibleProducts.isEmpty())
    }

    @Test fun `large catalogue selects first matching records after unmatched prefix without retaining payload`() = runTest {
        coEvery { stores.getStores(OrderChannel.MARKET) } returns ApiResult.Success(listOf(store(2)))
        coEvery { products.getProducts(OrderChannel.MARKET) } returns ApiResult.Success(
            (1L..80L).map { product(it).copy(storeId = 999) } + (81L..2000L).map(::product),
        )
        val vm = MarketHomeDiscoveryViewModel(stores, products, account)
        vm.ensureLoaded(OrderChannel.MARKET)
        advanceUntilIdle()
        assertEquals((81L..86L).toList(), vm.state.value.visibleProducts.map { it.first.id })
        assertEquals(6, vm.state.value.products!!.size)
        coVerify(exactly = 1) { products.getProducts(OrderChannel.MARKET) }
        coVerify(exactly = 0) { products.getStoreProducts(any(), any(), any(), any(), any()) }
    }

    @Test fun `failed or empty merchant dataset does not trigger a channel product fetch`() = runTest {
        coEvery { stores.getStores(OrderChannel.MARKET) } returnsMany listOf(ApiResult.Error("Offline"), ApiResult.Success(emptyList()))
        val vm = MarketHomeDiscoveryViewModel(stores, products, account)
        vm.ensureLoaded(OrderChannel.MARKET)
        advanceUntilIdle()
        assertEquals("Offline", vm.state.value.storesError)
        assertFalse(vm.state.value.productsLoading)
        vm.retry()
        advanceUntilIdle()
        assertTrue(vm.state.value.ready)
        assertTrue(vm.state.value.visibleProducts.isEmpty())
        coVerify(exactly = 0) { products.getProducts(any()) }
    }

    private fun store(id: Long) = Store(id, "FIXTURE-$id", "Fixture Store $id", StoreType.GROCERY, "GROCERY",
        null, null, true, true, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 10, null, null,
        OrderChannel.MARKET, reportedCurrency = "INR")

    private fun product(id: Long) = Product(id, "Fixture product $id", null, BigDecimal.TEN, 8, null, null, true,
        storeId = 2, storeName = "Fixture Store 2", orderChannel = OrderChannel.MARKET)
}
