package com.thinking.orderapplication.ui.navigation

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.StoreRepository
import io.mockk.coEvery
import io.mockk.mockk
import java.math.BigDecimal
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CustomerSearchViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val stores: StoreRepository = mockk()
    private val products: ProductRepository = mockk()

    @Test fun `query filter results and scroll survive child navigation state`() = runTest {
        stubCatalog()
        val savedState = SavedStateHandle()
        val viewModel = CustomerSearchViewModel(stores, products, savedState)
        advanceUntilIdle()

        viewModel.updateQuery("fish")
        viewModel.selectFilter(CustomerSearchFilter.FOOD)
        viewModel.rememberScroll(5, 24)

        assertEquals(listOf("QA Fish Market"), viewModel.state.value.visibleStores.map { it.name })
        assertEquals(listOf("Rohu Fish"), viewModel.state.value.visibleProducts.map { it.name })
        assertEquals(5, viewModel.state.value.scrollIndex)
        assertEquals(24, viewModel.state.value.scrollOffset)

        val recreated = CustomerSearchViewModel(stores, products, savedState)
        advanceUntilIdle()
        assertEquals("fish", recreated.state.value.query)
        assertEquals(CustomerSearchFilter.FOOD, recreated.state.value.filter)
        assertEquals(5, recreated.state.value.scrollIndex)
        assertEquals(24, recreated.state.value.scrollOffset)
        assertEquals(listOf("Rohu Fish"), recreated.state.value.visibleProducts.map { it.name })
    }

    private fun stubCatalog() {
        coEvery { stores.getStores(OrderChannel.FOOD) } returns ApiResult.Success(listOf(store(1, "QA Fish Market", OrderChannel.FOOD)))
        coEvery { stores.getStores(OrderChannel.MARKET) } returns ApiResult.Success(listOf(store(2, "Demo Restaurant", OrderChannel.MARKET)))
        coEvery { products.getProducts(OrderChannel.FOOD) } returns ApiResult.Success(listOf(product(1, "Rohu Fish", OrderChannel.FOOD)))
        coEvery { products.getProducts(OrderChannel.MARKET) } returns ApiResult.Success(listOf(product(2, "Lemon Soda", OrderChannel.MARKET)))
    }

    private fun store(id: Long, name: String, channel: OrderChannel) = Store(
        id = id,
        code = "DEMO-$id",
        name = name,
        type = StoreType.MARKET,
        rawType = "MARKET",
        description = "Demo store",
        imageUrl = null,
        active = true,
        acceptingOrders = true,
        minimumOrderAmount = BigDecimal.ZERO,
        deliveryFee = BigDecimal.ZERO,
        handlingFee = BigDecimal.ZERO,
        estimatedPreparationMinutes = 10,
        createdAt = null,
        updatedAt = null,
        orderChannel = channel,
    )

    private fun product(id: Long, name: String, channel: OrderChannel) = Product(
        id = id,
        name = name,
        description = "Demo product",
        price = BigDecimal.TEN,
        stock = 10,
        createdAt = null,
        updatedAt = null,
        active = true,
        storeId = 1,
        storeName = "Demo",
        orderChannel = channel,
    )
}
