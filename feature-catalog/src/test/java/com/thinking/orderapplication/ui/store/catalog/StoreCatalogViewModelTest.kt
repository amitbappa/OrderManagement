package com.thinking.orderapplication.ui.store.catalog

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductPage
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.domain.common.ApiResult
import io.mockk.coEvery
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

    private fun createViewModel() = StoreCatalogViewModel(
        SavedStateHandle(mapOf(StoreCatalogViewModel.STORE_ID_KEY to 1L)), stores, products,
    )
    private fun store() = Store(1, "M", "Market", StoreType.MARKET, "MARKET", null, null, true, true, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 10, null, null)
    private fun category() = Category(4, 1, "Market", "Fruit", null, null, 1, true, null, null)
    private fun product() = Product(2, "Apple", null, BigDecimal.ONE, 2, null, null, true)
    private fun page(vararg values: Product) = ProductPage(values.toList(), 0, 20, values.size.toLong(), if (values.isEmpty()) 0 else 1, true, true, values.isEmpty())
}
