package com.thinking.orderapplication.ui.store.catalog

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.channel.RouteScreenOrderChannelResolver
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductPage
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.domain.common.ApiResult
import io.mockk.coEvery
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class StoreCatalogViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val stores: StoreRepository = mockk()
    private val products: ProductRepository = mockk()
    private var generation = SessionGeneration("buyer-a")
    private val session = object : AccountSession {
        override suspend fun currentGeneration() = generation
        override suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean {
            if (generation != this@StoreCatalogViewModelTest.generation) return false
            update()
            return true
        }
    }

    @Test fun `loads catalog and category selection calls backend identifier`() = runTest {
        coEvery { stores.getDisclosures(1) } returns mapOf("legalName" to "Synthetic seller", "foodRegistration" to "12345678901234")
        coEvery { stores.getStore(1, OrderChannel.MARKET) } returns ApiResult.Success(store())
        coEvery { stores.getCategories(1, OrderChannel.MARKET) } returns ApiResult.Success(listOf(category()))
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, null, 0, 20) } returns ApiResult.Success(page(product()))
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, 4, 0, 20) } returns ApiResult.Success(page(product()))
        val viewModel = createViewModel()
        dispatcher.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Market", viewModel.uiState.value.store?.name)
        assertEquals("Synthetic seller", viewModel.uiState.value.disclosures["legalName"])
        viewModel.selectCategory(4)
        dispatcher.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(4L, viewModel.uiState.value.selectedCategoryId)
        coVerify(exactly = 1) { products.getStoreProducts(1, OrderChannel.MARKET, 4, 0, 20) }
    }

    @Test fun `empty page is an empty catalog not an error`() = runTest {
        coEvery { stores.getDisclosures(1) } returns mapOf("legalName" to "Synthetic seller", "foodRegistration" to "12345678901234")
        coEvery { stores.getStore(1, OrderChannel.MARKET) } returns ApiResult.Success(store())
        coEvery { stores.getCategories(1, OrderChannel.MARKET) } returns ApiResult.Success(emptyList())
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, null, 0, 20) } returns ApiResult.Success(page())
        val viewModel = createViewModel()
        dispatcher.testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.products.isEmpty())
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test fun `recreated catalog hydrates selected category and previously loaded pages before restoring anchor`() = runTest {
        stubCatalog()
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, 4, 0, 20) } returns
            ApiResult.Success(page(product()).copy(last = false, totalPages = 2))
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, 4, 1, 20) } returns
            ApiResult.Success(page(product().copy(id = 3)).copy(pageNumber = 1, first = false))
        val handle = handle()
        val original = createViewModel(handle)
        idle()
        original.selectCategory(4)
        idle()
        original.loadMore()
        original.loadMore()
        idle()
        val bottom = CatalogScroll("product:3", 73, CatalogBottom("3:product:3", 720, 1000, 1f))
        original.rememberScroll(4, bottom)
        val restored = createViewModel(copyHandle(handle))
        restored.loadCatalog()
        idle()
        val state = restored.uiState.value
        assertEquals(4L, state.selectedCategoryId)
        assertEquals(listOf(2L, 3L), state.products.map { it.id })
        assertEquals(1, state.currentPage)
        assertEquals(bottom, state.scroll)
        coVerify(exactly = 1) { products.getStoreProducts(1, OrderChannel.MARKET, null, 0, 20) }
        coVerify(exactly = 2) { products.getStoreProducts(1, OrderChannel.MARKET, 4, 0, 20) }
        coVerify(exactly = 2) { products.getStoreProducts(1, OrderChannel.MARKET, 4, 1, 20) }
    }

    @Test fun `removed category resets to All and new account cannot inherit prior scope`() = runTest {
        stubCatalog()
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, 4, 0, 20) } returns ApiResult.Success(page(product()))
        val handle = handle()
        val original = createViewModel(handle)
        idle()
        original.selectCategory(4)
        idle()
        original.rememberScroll(4, CatalogScroll("product:2", 41, CatalogBottom("2:product:2", 720, 1000, 1f)))
        val previous = copyHandle(handle)
        coEvery { stores.getCategories(1, OrderChannel.MARKET) } returns ApiResult.Success(emptyList())
        val removed = createViewModel(copyHandle(previous))
        idle()
        assertEquals(null, removed.uiState.value.selectedCategoryId)
        assertEquals(CatalogScroll(), removed.uiState.value.scroll)
        coEvery { stores.getCategories(1, OrderChannel.MARKET) } returns ApiResult.Success(listOf(category()))
        generation = SessionGeneration("buyer-b")
        val replacement = createViewModel(copyHandle(previous))
        idle()
        assertEquals(null, replacement.uiState.value.selectedCategoryId)
        assertEquals(CatalogScroll(), replacement.uiState.value.scroll)
        coVerify(exactly = 1) { products.getStoreProducts(1, OrderChannel.MARKET, 4, 0, 20) }
    }

    @Test fun `missing anchor falls back safely and delayed page cannot overwrite another filter`() = runTest {
        stubCatalog()
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, 4, 0, 20) } returns
            ApiResult.Success(page(product()).copy(last = false, totalPages = 2))
        val delayed = CompletableDeferred<Unit>()
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, 4, 1, 20) } coAnswers {
            withContext(NonCancellable) { delayed.await() }
            ApiResult.Success(page(product().copy(id = 7)).copy(pageNumber = 1))
        }
        val handle = handle()
        val original = createViewModel(handle)
        idle()
        original.selectCategory(4)
        idle()
        original.rememberScroll(4, CatalogScroll("product:2", 90))
        val saved = copyHandle(handle)
        original.loadMore()
        original.loadMore()
        idle()
        original.selectCategory(null)
        idle()
        delayed.complete(Unit)
        idle()
        assertEquals(null, original.uiState.value.selectedCategoryId)
        assertEquals(listOf(2L), original.uiState.value.products.map { it.id })
        assertTrue(!original.uiState.value.isLoadingMore)
        coVerify(exactly = 1) { products.getStoreProducts(1, OrderChannel.MARKET, 4, 1, 20) }
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, 4, 0, 20) } returns
            ApiResult.Success(page(product().copy(id = 5)))
        val restored = createViewModel(saved)
        idle()
        assertEquals(4L, restored.uiState.value.selectedCategoryId)
        assertEquals(CatalogScroll(), restored.uiState.value.scroll)
        assertEquals(listOf(5L), restored.uiState.value.products.map { it.id })
    }

    @Test fun `retained state cannot cross store or channel`() = runTest {
        stubCatalog()
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, 4, 0, 20) } returns ApiResult.Success(page(product()))
        val handle = handle()
        val original = createViewModel(handle)
        idle()
        original.selectCategory(4)
        idle()
        original.rememberScroll(4, CatalogScroll("product:2", 12))
        coEvery { stores.getDisclosures(2) } returns emptyMap()
        coEvery { stores.getStore(2, OrderChannel.MARKET) } returns ApiResult.Success(store().copy(id = 2))
        coEvery { stores.getCategories(2, OrderChannel.MARKET) } returns ApiResult.Success(listOf(category().copy(storeId = 2)))
        coEvery { products.getStoreProducts(2, OrderChannel.MARKET, null, 0, 20) } returns ApiResult.Success(page())
        val otherStore = createViewModel(copyHandle(handle).apply { set(StoreCatalogViewModel.STORE_ID_KEY, 2L) })
        idle()
        assertEquals(null, otherStore.uiState.value.selectedCategoryId)
        assertEquals(CatalogScroll(), otherStore.uiState.value.scroll)
        coEvery { stores.getStore(1, OrderChannel.FOOD) } returns ApiResult.Success(store())
        coEvery { stores.getCategories(1, OrderChannel.FOOD) } returns ApiResult.Success(listOf(category()))
        coEvery { products.getStoreProducts(1, OrderChannel.FOOD, null, 0, 20) } returns ApiResult.Success(page())
        val food = createViewModel(copyHandle(handle).apply { set(ORDER_CHANNEL_ROUTE_ARGUMENT, "FOOD") })
        idle()
        assertEquals(null, food.uiState.value.selectedCategoryId)
        assertEquals(CatalogScroll(), food.uiState.value.scroll)
    }

    @Test fun `unavailable category after metadata read falls back and old session cannot publish a page`() = runTest {
        stubCatalog()
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, 4, 0, 20) } returns ApiResult.Success(page(product()))
        val handle = handle()
        val original = createViewModel(handle)
        idle()
        original.selectCategory(4)
        idle()
        original.rememberScroll(4, CatalogScroll("product:2", 12))
        val saved = copyHandle(handle)
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, 4, 0, 20) } returns ApiResult.Error("Removed", 404)
        val removed = createViewModel(saved)
        idle()
        assertEquals(null, removed.uiState.value.selectedCategoryId)
        assertEquals(CatalogScroll(), removed.uiState.value.scroll)
        assertTrue(removed.uiState.value.categories.isEmpty())
        val delayed = CompletableDeferred<Unit>()
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, null, 0, 20) } coAnswers {
            delayed.await()
            ApiResult.Success(page(product().copy(id = 9)))
        }
        val oldSession = createViewModel()
        idle()
        generation = SessionGeneration("buyer-b")
        delayed.complete(Unit)
        idle()
        assertTrue(oldSession.uiState.value.products.isEmpty())
    }

    private fun stubCatalog() {
        coEvery { stores.getDisclosures(1) } returns emptyMap()
        coEvery { stores.getStore(1, OrderChannel.MARKET) } returns ApiResult.Success(store())
        coEvery { stores.getCategories(1, OrderChannel.MARKET) } returns ApiResult.Success(listOf(category()))
        coEvery { products.getStoreProducts(1, OrderChannel.MARKET, null, 0, 20) } returns ApiResult.Success(page(product()))
    }

    private fun idle() = dispatcher.testDispatcher.scheduler.advanceUntilIdle()
    private fun handle() = SavedStateHandle(mapOf(StoreCatalogViewModel.STORE_ID_KEY to 1L, ORDER_CHANNEL_ROUTE_ARGUMENT to "MARKET"))
    private fun copyHandle(handle: SavedStateHandle) = SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })
    private fun createViewModel(handle: SavedStateHandle = handle()) = StoreCatalogViewModel(handle, stores, products, session, RouteScreenOrderChannelResolver)
    private fun store() = Store(1, "M", "Market", StoreType.MARKET, "MARKET", null, null, true, true, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 10, null, null)
    private fun category() = Category(4, 1, "Market", "Fruit", null, null, 1, true, null, null)
    private fun product() = Product(2, "Apple", null, BigDecimal.ONE, 2, null, null, true)
    private fun page(vararg values: Product) = ProductPage(values.toList(), 0, 20, values.size.toLong(), if (values.isEmpty()) 0 else 1, true, true, values.isEmpty())
}
