package com.thinking.orderapplication.ui.navigation

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.repository.StoreRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.math.BigDecimal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class HomeDiscoveryViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val repository: StoreRepository = mockk()
    @org.junit.Before fun legacyCapability() {
        coEvery { repository.getDiscoveryMetadata(any()) } returns ApiResult.Error("Disabled", 404, "DISCOVERY_NOT_ENABLED")
    }

    @Test fun `menu sections join by returned store IDs and preserve server merchant order`() = runTest {
        stub(
            listOf(store(3), store(1), store(2), store(1)),
            listOf(category(15, 1, "Pizza"), category(91, 2, "Pizza"), category(70, 1, "Pizza"), category(24, 3, "Indian")),
        )
        val vm = HomeDiscoveryViewModel(repository, SavedStateHandle())
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        assertEquals(listOf(3L, 1L, 2L), vm.state.value.restaurants.map { it.id })
        vm.selectCategory("Pizza")
        assertEquals(listOf(1L, 2L), vm.state.value.restaurants.map { it.id })
        assertEquals(listOf("Pizza", "Indian"), vm.state.value.categoryNames)
        vm.selectCategory("Indian")
        assertEquals(listOf(3L), vm.state.value.restaurants.map { it.id })
        vm.selectCategory(null)
        assertEquals(listOf(3L, 1L, 2L), vm.state.value.restaurants.map { it.id })
        coVerify(exactly = 1) { repository.getStores(OrderChannel.FOOD) }
        coVerify(exactly = 1) { repository.getChannelCategories(OrderChannel.FOOD) }
    }

    @Test fun `Biryani is not inferred from Indian or restaurant names`() = runTest {
        stub(listOf(store(1).copy(name = "Biryani House")), listOf(category(55, 1, "Indian")))
        val vm = HomeDiscoveryViewModel(repository, SavedStateHandle())
        vm.selectCategory("Biryani")
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        assertTrue(vm.state.value.unsupportedCategory)
        assertTrue(vm.state.value.restaurants.isEmpty())
        assertNull(vm.state.value.errorMessage)
    }

    @Test fun `rapid category and mode changes cannot publish another category or channel`() = runTest {
        val response = CompletableDeferred<ApiResult<List<Category>>>()
        coEvery { repository.getStores(OrderChannel.FOOD) } returns ApiResult.Success(listOf(store(1), store(2)))
        coEvery { repository.getChannelCategories(OrderChannel.FOOD) } coAnswers { response.await() }
        val vm = HomeDiscoveryViewModel(repository, SavedStateHandle())
        vm.ensureLoaded(OrderChannel.MARKET)
        coVerify(exactly = 0) { repository.getStores(any()) }
        vm.ensureLoaded(OrderChannel.FOOD)
        vm.ensureLoaded(OrderChannel.FOOD)
        vm.selectCategory("Pizza")
        advanceUntilIdle()
        vm.ensureLoaded(OrderChannel.MARKET)
        vm.selectCategory("Biryani")
        response.complete(ApiResult.Success(listOf(category(17, 1, "Pizza"), category(28, 2, "Biryani"))))
        advanceUntilIdle()
        assertEquals("Biryani", vm.state.value.selectedCategory)
        assertEquals(listOf(2L), vm.state.value.restaurants.map { it.id })
        vm.ensureLoaded(OrderChannel.FOOD)
        coVerify(exactly = 1) { repository.getStores(OrderChannel.FOOD) }
        coVerify(exactly = 1) { repository.getChannelCategories(OrderChannel.FOOD) }
        coVerify(exactly = 0) { repository.getStores(OrderChannel.MARKET) }
    }

    @Test fun `saved selection restores after refetch and exact label case whitespace normalization`() = runTest {
        stub(listOf(store(1)), listOf(category(43, 1, " Pizza ")))
        val saved = SavedStateHandle()
        val original = HomeDiscoveryViewModel(repository, saved)
        original.selectCategory("pizza")
        val recreated = HomeDiscoveryViewModel(repository, saved)
        assertEquals("pizza", recreated.state.value.selectedCategory)
        recreated.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        assertFalse(recreated.state.value.unsupportedCategory)
        assertEquals(listOf(1L), recreated.state.value.restaurants.map { it.id })
    }

    @Test fun `category failure does not hide All and retry only reloads failed metadata`() = runTest {
        coEvery { repository.getStores(OrderChannel.FOOD) } returns ApiResult.Success(listOf(store(1)))
        coEvery { repository.getChannelCategories(OrderChannel.FOOD) } returnsMany listOf(
            ApiResult.Error("Offline"), ApiResult.Success(listOf(category(18, 1, "Pizza"))),
        )
        val vm = HomeDiscoveryViewModel(repository, SavedStateHandle())
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        assertEquals(1, vm.state.value.restaurants.size)
        assertEquals("Offline", vm.state.value.warningMessage)
        assertTrue(vm.state.value.resultsReady)
        vm.selectCategory("Pizza")
        assertEquals("Offline", vm.state.value.errorMessage)
        assertFalse(vm.state.value.resultsReady)
        assertFalse(vm.state.value.unsupportedCategory)
        vm.retry()
        vm.retry()
        advanceUntilIdle()
        assertEquals(1, vm.state.value.restaurants.size)
        assertNull(vm.state.value.errorMessage)
        coVerify(exactly = 1) { repository.getStores(OrderChannel.FOOD) }
        coVerify(exactly = 2) { repository.getChannelCategories(OrderChannel.FOOD) }
    }

    @Test fun `store failure retains successful metadata for retry and empty response is not an error`() = runTest {
        coEvery { repository.getStores(OrderChannel.FOOD) } returnsMany listOf(ApiResult.Error("Offline"), ApiResult.Success(emptyList()))
        coEvery { repository.getChannelCategories(OrderChannel.FOOD) } returns ApiResult.Success(emptyList())
        val vm = HomeDiscoveryViewModel(repository, SavedStateHandle())
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        assertEquals("Offline", vm.state.value.errorMessage)
        vm.retry()
        advanceUntilIdle()
        assertTrue(vm.state.value.restaurants.isEmpty())
        assertTrue(vm.state.value.resultsReady)
        assertNull(vm.state.value.errorMessage)
        assertFalse(vm.state.value.unsupportedCategory)
        coVerify(exactly = 1) { repository.getChannelCategories(OrderChannel.FOOD) }
    }

    @Test fun `inactive foreign orphan and nonrestaurant data never becomes Food results`() = runTest {
        stub(
            listOf(store(1), store(2).copy(orderChannel = OrderChannel.MARKET), store(3).copy(active = false), store(4).copy(type = StoreType.GROCERY)),
            listOf(category(1, 1, "Pizza"), category(2, 1, "Biryani").copy(active = false),
                category(3, 1, "Burger").copy(orderChannel = OrderChannel.MARKET), category(4, 99, "Chinese")),
        )
        val vm = HomeDiscoveryViewModel(repository, SavedStateHandle())
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        assertEquals(listOf(1L), vm.state.value.restaurants.map { it.id })
        assertEquals(listOf("Pizza"), vm.state.value.categoryNames)
        vm.selectCategory("Chinese")
        assertTrue(vm.state.value.unsupportedCategory)
        assertTrue(vm.state.value.restaurants.isEmpty())
    }

    @Test fun `complete failure is not empty success and one guarded retry reloads both failed reads`() = runTest {
        val stores = CompletableDeferred<ApiResult<List<Store>>>()
        val categories = CompletableDeferred<ApiResult<List<Category>>>()
        coEvery { repository.getStores(OrderChannel.FOOD) } returnsMany listOf(ApiResult.Error("Stores offline")) coAndThen { stores.await() }
        coEvery { repository.getChannelCategories(OrderChannel.FOOD) } returnsMany listOf(ApiResult.Error("Categories offline")) coAndThen { categories.await() }
        val vm = HomeDiscoveryViewModel(repository, SavedStateHandle())
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        assertFalse(vm.state.value.isLoading)
        assertFalse(vm.state.value.resultsReady)
        assertEquals("Stores offline", vm.state.value.errorMessage)
        assertNull(vm.state.value.warningMessage)
        assertFalse(vm.state.value.unsupportedCategory)
        vm.retry()
        vm.retry()
        vm.refresh() // Cannot overlap the retry or mutate its pending request flags.
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        assertTrue(vm.state.value.isLoading)
        stores.complete(ApiResult.Success(listOf(store(1))))
        categories.complete(ApiResult.Success(listOf(category(91, 1, "Pizza"))))
        advanceUntilIdle()
        assertTrue(vm.state.value.resultsReady)
        assertNull(vm.state.value.errorMessage)
        assertNull(vm.state.value.warningMessage)
        vm.retry() // Nothing failed: no additional reads.
        advanceUntilIdle()
        coVerify(exactly = 2) { repository.getStores(OrderChannel.FOOD) }
        coVerify(exactly = 2) { repository.getChannelCategories(OrderChannel.FOOD) }
    }

    @Test fun `empty store success plus metadata failure is a partial success without an availability promise`() = runTest {
        coEvery { repository.getStores(OrderChannel.FOOD) } returns ApiResult.Success(emptyList())
        coEvery { repository.getChannelCategories(OrderChannel.FOOD) } returns ApiResult.Error("Metadata offline")
        val vm = HomeDiscoveryViewModel(repository, SavedStateHandle())
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        assertTrue(vm.state.value.resultsReady)
        assertTrue(vm.state.value.restaurants.isEmpty())
        assertNull(vm.state.value.errorMessage)
        assertEquals("Metadata offline", vm.state.value.warningMessage)
    }

    @Test fun `failed refresh keeps valid results and retry only reads the failed dataset`() = runTest {
        stub(listOf(store(1)), listOf(category(91, 1, "Pizza")))
        val vm = HomeDiscoveryViewModel(repository, SavedStateHandle())
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        vm.selectCategory("Pizza")
        coEvery { repository.getStores(OrderChannel.FOOD) } returns ApiResult.Error("Refresh offline")
        vm.refresh()
        assertTrue(vm.state.value.resultsReady)
        assertTrue(vm.state.value.isRefreshing)
        advanceUntilIdle()
        assertEquals(listOf(1L), vm.state.value.restaurants.map { it.id })
        assertEquals("Pizza", vm.state.value.selectedCategory)
        assertNull(vm.state.value.errorMessage)
        assertEquals("Refresh offline", vm.state.value.warningMessage)
        coEvery { repository.getStores(OrderChannel.FOOD) } returns ApiResult.Success(listOf(store(1), store(2)))
        vm.retry()
        vm.retry()
        advanceUntilIdle()
        assertNull(vm.state.value.warningMessage)
        coVerify(exactly = 3) { repository.getStores(OrderChannel.FOOD) }
        coVerify(exactly = 2) { repository.getChannelCategories(OrderChannel.FOOD) }
    }

    @Test fun `removed valid category falls back to All with notice and persists that active query`() = runTest {
        stub(listOf(store(1), store(2)), listOf(category(91, 1, "Indian"), category(92, 2, "Pizza")))
        val saved = SavedStateHandle()
        val vm = HomeDiscoveryViewModel(repository, saved)
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        vm.selectCategory("Indian")
        coEvery { repository.getChannelCategories(OrderChannel.FOOD) } returns ApiResult.Success(listOf(category(92, 2, "Pizza")))
        vm.refresh()
        advanceUntilIdle()
        assertNull(vm.state.value.selectedCategory)
        assertEquals("Indian", vm.state.value.removedCategory)
        assertEquals(listOf(1L, 2L), vm.state.value.restaurants.map { it.id })
        assertFalse(vm.state.value.unsupportedCategory)
        val recreated = HomeDiscoveryViewModel(repository, saved)
        assertNull(recreated.state.value.selectedCategory)
        assertEquals("Indian", recreated.state.value.removedCategory)
        vm.selectCategory("Pizza")
        assertNull(vm.state.value.removedCategory)
        assertEquals(listOf(2L), vm.state.value.restaurants.map { it.id })
    }

    @Test fun `complete refresh failure keeps cached query and never treats failed metadata as removal`() = runTest {
        stub(listOf(store(1)), listOf(category(91, 1, "Pizza")))
        val vm = HomeDiscoveryViewModel(repository, SavedStateHandle())
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        vm.selectCategory("Pizza")
        coEvery { repository.getStores(OrderChannel.FOOD) } returns ApiResult.Error("Stores offline")
        coEvery { repository.getChannelCategories(OrderChannel.FOOD) } returns ApiResult.Error("Categories offline")
        vm.refresh()
        advanceUntilIdle()
        assertTrue(vm.state.value.resultsReady)
        assertEquals("Pizza", vm.state.value.selectedCategory)
        assertEquals(listOf(1L), vm.state.value.restaurants.map { it.id })
        assertEquals("Stores offline", vm.state.value.warningMessage)
        assertNull(vm.state.value.errorMessage)
        assertNull(vm.state.value.removedCategory)
        assertFalse(vm.state.value.unsupportedCategory)
    }

    @Test fun `legacy removed saved category waits through failure then falls back after successful retry`() = runTest {
        val saved = SavedStateHandle(mapOf("homeFoodMenuSection" to "Indian"))
        coEvery { repository.getStores(OrderChannel.FOOD) } returns ApiResult.Success(listOf(store(1)))
        coEvery { repository.getChannelCategories(OrderChannel.FOOD) } returnsMany listOf(
            ApiResult.Error("Offline"), ApiResult.Success(listOf(category(91, 1, "Pizza"))),
        )
        val vm = HomeDiscoveryViewModel(repository, saved)
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        assertEquals("Indian", vm.state.value.selectedCategory)
        assertFalse(vm.state.value.resultsReady)
        assertNull(vm.state.value.removedCategory)
        vm.retry()
        advanceUntilIdle()
        assertTrue(vm.state.value.resultsReady)
        assertNull(vm.state.value.selectedCategory)
        assertEquals("Indian", vm.state.value.removedCategory)
        coVerify(exactly = 1) { repository.getStores(OrderChannel.FOOD) }
    }

    @Test fun `unsupported explicit selection stays unsupported after recreation without inferring a mapping`() = runTest {
        stub(listOf(store(1)), listOf(category(91, 1, "Indian")))
        val saved = SavedStateHandle()
        val vm = HomeDiscoveryViewModel(repository, saved)
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        vm.selectCategory("Biryani")
        val recreated = HomeDiscoveryViewModel(repository, saved)
        recreated.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        assertEquals("Biryani", recreated.state.value.selectedCategory)
        assertTrue(recreated.state.value.unsupportedCategory)
        assertTrue(recreated.state.value.restaurants.isEmpty())
        assertNull(recreated.state.value.removedCategory)
    }

    @Test fun `refresh finishing after another category selection uses current query and never overlaps requests`() = runTest {
        stub(listOf(store(1), store(2)), listOf(category(91, 1, "Indian"), category(92, 2, "Pizza")))
        val vm = HomeDiscoveryViewModel(repository, SavedStateHandle())
        vm.ensureLoaded(OrderChannel.FOOD)
        advanceUntilIdle()
        vm.selectCategory("Pizza")
        val response = CompletableDeferred<ApiResult<List<Category>>>()
        coEvery { repository.getChannelCategories(OrderChannel.FOOD) } coAnswers { response.await() }
        vm.refresh()
        vm.selectCategory("Indian")
        vm.ensureLoaded(OrderChannel.MARKET)
        vm.refresh()
        advanceUntilIdle()
        response.complete(ApiResult.Success(listOf(category(91, 1, "Indian"))))
        advanceUntilIdle()
        assertEquals("Indian", vm.state.value.selectedCategory)
        assertEquals(listOf(1L), vm.state.value.restaurants.map { it.id })
        assertNull(vm.state.value.removedCategory)
        coVerify(exactly = 2) { repository.getStores(OrderChannel.FOOD) }
        coVerify(exactly = 2) { repository.getChannelCategories(OrderChannel.FOOD) }
        coVerify(exactly = 0) { repository.getStores(OrderChannel.MARKET) }
    }

    private fun stub(stores: List<Store>, categories: List<Category>) {
        coEvery { repository.getStores(OrderChannel.FOOD) } returns ApiResult.Success(stores)
        coEvery { repository.getChannelCategories(OrderChannel.FOOD) } returns ApiResult.Success(categories)
    }

    private fun store(id: Long) = Store(
        id, "R$id", "Restaurant $id", StoreType.RESTAURANT, "RESTAURANT", null, null, true, true,
        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 10, null, null, OrderChannel.FOOD,
    )

    private fun category(id: Long, storeId: Long, name: String) = Category(
        id, storeId, "Restaurant $storeId", name, null, null, 0, true, null, null, OrderChannel.FOOD,
    )
}
