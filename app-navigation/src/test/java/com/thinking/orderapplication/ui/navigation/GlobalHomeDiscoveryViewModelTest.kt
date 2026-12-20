package com.thinking.orderapplication.ui.navigation

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.repository.StoreRepository
import io.mockk.*
import java.math.BigDecimal
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GlobalHomeDiscoveryViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val repo: StoreRepository = mockk()
    private val categories = listOf(category("all", DiscoveryResultKind.RESTAURANTS), category("biryani"), category("pizza"),
        category("burger"), category("desserts"), category("bengali", DiscoveryResultKind.RESTAURANTS),
        category("chinese", DiscoveryResultKind.RESTAURANTS, listOf(DiscoveryResultKind.RESTAURANTS)))
    private val metadata = DiscoveryMetadata(12, categories)
    @Before fun setup() {
        coEvery { repo.getDiscoveryMetadata(any()) } returns ApiResult.Success(metadata)
        coEvery { repo.getDiscoveryPage(any(), any(), any()) } answers {
            ApiResult.Success(page(if (secondArg<DiscoveryResultKind>() == DiscoveryResultKind.DISHES) listOf(dish(9)) else emptyList()))
        }
    }
    private fun vm(saved: SavedStateHandle = SavedStateHandle()) = HomeDiscoveryViewModel(repo, saved)
    private fun HomeDiscoveryViewModel.global() = state.value.global!!

    @Test fun `metadata defaults and saved per-category overrides are authoritative`() = runTest {
        val saved = SavedStateHandle(); val vm = vm(saved)
        vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        assertEquals(DiscoveryResultKind.RESTAURANTS, vm.global().kind)
        vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        assertEquals(DiscoveryResultKind.DISHES, vm.global().kind)
        assertEquals(9L, vm.global().dishes.single().product.id)
        vm.selectResultKind(DiscoveryResultKind.RESTAURANTS); advanceUntilIdle()
        vm.selectGlobalCategory("pizza"); advanceUntilIdle()
        assertEquals(DiscoveryResultKind.DISHES, vm.global().kind)
        vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        assertEquals(DiscoveryResultKind.RESTAURANTS, vm.global().kind)
        val recreated = vm(saved); recreated.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        assertEquals("biryani", recreated.global().categoryKey)
        assertEquals(DiscoveryResultKind.RESTAURANTS, recreated.global().kind)
        coVerify(exactly = 0) { repo.getStores(any()) }
    }

    @Test fun `Bengali Chinese and dish categories use their own endpoint kinds`() = runTest {
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        listOf("biryani", "pizza", "burger", "desserts").forEach { key ->
            vm.selectGlobalCategory(key); advanceUntilIdle()
            coVerify(exactly = 1) { repo.getDiscoveryPage(key, DiscoveryResultKind.DISHES, null) }
        }
        listOf("bengali", "chinese").forEach { key ->
            vm.selectGlobalCategory(key); advanceUntilIdle()
            coVerify(exactly = 1) { repo.getDiscoveryPage(key, DiscoveryResultKind.RESTAURANTS, null) }
        }
        vm.selectResultKind(DiscoveryResultKind.DISHES); advanceUntilIdle()
        assertEquals(DiscoveryResultKind.RESTAURANTS, vm.global().kind)
        coVerify(exactly = 0) { repo.getDiscoveryPage("chinese", DiscoveryResultKind.DISHES, any()) }
    }

    @Test fun `only explicit disabled capability falls back to legacy`() = runTest {
        coEvery { repo.getDiscoveryMetadata(any()) } returns ApiResult.Error("Disabled", 404, "DISCOVERY_NOT_ENABLED")
        coEvery { repo.getStores(OrderChannel.FOOD) } returns ApiResult.Success(emptyList())
        coEvery { repo.getChannelCategories(OrderChannel.FOOD) } returns ApiResult.Success(emptyList())
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        assertNull(vm.state.value.global); assertTrue(vm.state.value.resultsReady)
        coVerify(exactly = 0) { repo.getDiscoveryPage(any(), any(), any()) }
    }

    @Test fun `network and generic 404 metadata errors never silently use legacy`() = runTest {
        coEvery { repo.getDiscoveryMetadata(any()) } returnsMany listOf(ApiResult.Error("Offline"), ApiResult.Error("Not found", 404), ApiResult.Success(metadata))
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        assertEquals("Offline", vm.global().error); assertFalse(vm.global().ready)
        vm.retry(); vm.retry(); advanceUntilIdle(); assertEquals("Not found", vm.global().error)
        vm.retry(); advanceUntilIdle(); assertTrue(vm.global().ready)
        coVerify(exactly = 3) { repo.getDiscoveryMetadata(any()) }
        coVerify(exactly = 0) { repo.getStores(any()) }
    }

    @Test fun `successful empty is ready and does not remove selected category`() = runTest {
        coEvery { repo.getDiscoveryPage("biryani", any(), any()) } returns ApiResult.Success(page())
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        assertTrue(vm.global().ready); assertTrue(vm.global().dishes.isEmpty())
        assertEquals("biryani", vm.global().categoryKey); assertNull(vm.global().error)
    }

    @Test fun `full query failure retries same Biryani without All fallback`() = runTest {
        coEvery { repo.getDiscoveryPage("biryani", any(), any()) } returnsMany listOf(ApiResult.Error("Unavailable", 503), ApiResult.Success(page(listOf(dish(3)))))
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        assertFalse(vm.global().ready); assertEquals("biryani", vm.global().categoryKey)
        vm.retry(); vm.retry(); advanceUntilIdle()
        assertEquals(3L, vm.global().dishes.single().product.id)
        coVerify(exactly = 2) { repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES, null) }
    }

    @Test fun `partial availability remains ready and refresh failure retains valid prices`() = runTest {
        coEvery { repo.getDiscoveryPage("biryani", any(), any()) } returnsMany listOf(
            ApiResult.Success(page(listOf(dish(4)), partial = true)), ApiResult.Error("Offline"), ApiResult.Success(page(listOf(dish(5)))))
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        assertTrue(vm.global().partial); vm.retry(); advanceUntilIdle()
        assertEquals(4L, vm.global().dishes.single().product.id); assertEquals("Offline", vm.global().error)
        vm.retry(); advanceUntilIdle()
        assertFalse(vm.global().partial); assertEquals(5L, vm.global().dishes.single().product.id)
    }

    @Test fun `explicit append retry uses opaque cursor and deduplicates IDs`() = runTest {
        coEvery { repo.getDiscoveryPage("biryani", any(), null) } returns ApiResult.Success(page(listOf(dish(9), dish(8)), cursor = "signed+cursor/="))
        coEvery { repo.getDiscoveryPage("biryani", any(), "signed+cursor/=") } returnsMany listOf(ApiResult.Error("Offline"), ApiResult.Success(page(listOf(dish(8), dish(7)))))
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        vm.loadMore(); vm.loadMore(); advanceUntilIdle()
        assertEquals(listOf(9L, 8L), vm.global().dishes.map { it.product.id }); assertTrue(vm.global().hasNext)
        vm.retry(); advanceUntilIdle()
        assertEquals(listOf(9L, 8L, 7L), vm.global().dishes.map { it.product.id }); assertFalse(vm.global().hasNext)
        coVerify(exactly = 2) { repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES, "signed+cursor/=") }
    }

    @Test fun `stale noncooperative response cannot overwrite new category`() = runTest {
        val late = CompletableDeferred<ApiResult<DiscoveryPage>>()
        coEvery { repo.getDiscoveryPage("biryani", any(), any()) } coAnswers { withContext(NonCancellable) { late.await() } }
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        vm.selectGlobalCategory("biryani"); runCurrent()
        vm.selectGlobalCategory("pizza"); advanceUntilIdle()
        late.complete(ApiResult.Success(page(listOf(dish(1))))); advanceUntilIdle()
        assertEquals("pizza", vm.global().categoryKey); assertEquals(9L, vm.global().dishes.single().product.id)
    }

    @Test fun `Market cancels Food loading and returning resumes only the Food query`() = runTest {
        val late = CompletableDeferred<ApiResult<DiscoveryPage>>()
        coEvery { repo.getDiscoveryPage("biryani", any(), any()) } coAnswers { withContext(NonCancellable) { late.await() } }
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        vm.selectGlobalCategory("biryani"); runCurrent(); vm.ensureLoaded(OrderChannel.MARKET)
        late.complete(ApiResult.Success(page(listOf(dish(1))))); advanceUntilIdle()
        assertFalse(vm.global().ready)
        coEvery { repo.getDiscoveryPage("biryani", any(), any()) } returns ApiResult.Success(page(listOf(dish(2))))
        vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        assertEquals(2L, vm.global().dishes.single().product.id)
        coVerify(exactly = 0) { repo.getStores(OrderChannel.MARKET) }
    }

    @Test fun `restoration retains pending anchor readiness across append failure and retry`() = runTest {
        val saved = SavedStateHandle(mapOf("globalFoodCategory" to "biryani", "globalFoodPages" to arrayListOf("biryani|DISHES|2")))
        coEvery { repo.getDiscoveryPage("biryani", any(), null) } returns ApiResult.Success(page(listOf(dish(9)), "cursor"))
        coEvery { repo.getDiscoveryPage("biryani", any(), "cursor") } returnsMany listOf(ApiResult.Error("Offline"), ApiResult.Success(page(listOf(dish(8)))))
        val vm = vm(saved); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        assertFalse(vm.global().ready); assertEquals("Offline", vm.global().error)
        vm.retry(); advanceUntilIdle()
        assertTrue(vm.global().ready); assertEquals(listOf(9L, 8L), vm.global().dishes.map { it.product.id })
        coVerify(exactly = 1) { repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES, null) }
    }

    @Test fun `expired cursor has explicit restart and never replaces category`() = runTest {
        coEvery { repo.getDiscoveryPage("biryani", any(), null) } returns ApiResult.Success(page(listOf(dish(9)), "expired"))
        coEvery { repo.getDiscoveryPage("biryani", any(), "expired") } returns ApiResult.Error("Expired", 410, "DISCOVERY_CURSOR_EXPIRED")
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle(); vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        vm.loadMore(); advanceUntilIdle(); assertEquals("DISCOVERY_CURSOR_EXPIRED", vm.global().errorCode)
        coEvery { repo.getDiscoveryPage("biryani", any(), null) } returns ApiResult.Success(page(listOf(dish(7))))
        vm.retry(); advanceUntilIdle(); assertEquals("biryani", vm.global().categoryKey)
        assertEquals(7L, vm.global().dishes.single().product.id)
    }

    @Test fun `authoritative removal falls back explicitly while failed metadata does not`() = runTest {
        val saved = SavedStateHandle(mapOf("globalFoodCategory" to "biryani"))
        coEvery { repo.getDiscoveryMetadata(any()) } returnsMany listOf(ApiResult.Error("Offline"), ApiResult.Success(metadata.copy(categories = listOf(categories.first()))))
        val vm = vm(saved); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        assertEquals("biryani", vm.global().categoryKey)
        vm.retry(); advanceUntilIdle()
        assertEquals("all", vm.global().categoryKey); assertEquals("biryani", vm.global().removedCategory)
        assertEquals("all", saved.get<String>("globalFoodCategory"))
    }

    @Test fun `taxonomy mismatch is an error not empty and refresh validates metadata`() = runTest {
        coEvery { repo.getDiscoveryPage("biryani", any(), any()) } returns ApiResult.Success(page().copy(taxonomyRevision = 13))
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle(); vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        assertEquals("DISCOVERY_QUERY_CHANGED", vm.global().errorCode); assertFalse(vm.global().ready)
        coEvery { repo.getDiscoveryMetadata(any()) } returns ApiResult.Success(metadata.copy(taxonomyRevision = 13))
        vm.retry(); advanceUntilIdle(); assertTrue(vm.global().ready); assertEquals("biryani", vm.global().categoryKey)
    }

    @Test fun `cached switching and recomposition do not repeat successful reads`() = runTest {
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        vm.selectGlobalCategory("biryani"); advanceUntilIdle(); vm.selectGlobalCategory("pizza"); advanceUntilIdle()
        vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        repeat(10) { vm.ensureLoaded(OrderChannel.FOOD) }; advanceUntilIdle()
        coVerify(exactly = 1) { repo.getDiscoveryMetadata(any()) }
        coVerify(exactly = 1) { repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES, null) }
    }

    @Test fun `immediate metadata completion retains the in-flight page job guard`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val response = CompletableDeferred<ApiResult<DiscoveryPage>>()
            coEvery { repo.getDiscoveryPage("all", any(), any()) } coAnswers { response.await() }
            val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD)
            repeat(5) { vm.ensureLoaded(OrderChannel.FOOD); vm.retry(); vm.loadMore() }
            response.complete(ApiResult.Success(page())); advanceUntilIdle()
            assertTrue(vm.global().ready)
            coVerify(exactly = 1) { repo.getDiscoveryPage("all", DiscoveryResultKind.RESTAURANTS, null) }
        } finally { Dispatchers.setMain(dispatcher.testDispatcher) }
    }

    @Test fun `invalid restored override follows new metadata default and category keys remain separate`() = runTest {
        val saved = SavedStateHandle(mapOf("globalFoodCategory" to "chinese", "globalFoodKinds" to arrayListOf("chinese|DISHES"), "homeFoodMenuSection" to "Pizza"))
        val vm = vm(saved); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        assertEquals("chinese", vm.global().categoryKey)
        assertEquals(DiscoveryResultKind.RESTAURANTS, vm.global().kind)
        assertEquals("Pizza", saved.get<String>("homeFoodMenuSection"))
    }

    @Test fun `metadata refresh removing active category selects All with explicit notice`() = runTest {
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        coEvery { repo.getDiscoveryMetadata(any()) } returns ApiResult.Success(metadata.copy(taxonomyRevision = 13, categories = categories.filter { it.key != "biryani" }))
        coEvery { repo.getDiscoveryPage(any(), any(), any()) } returns ApiResult.Success(page().copy(taxonomyRevision = 13))
        vm.refresh(); advanceUntilIdle()
        assertEquals("all", vm.global().categoryKey); assertEquals("biryani", vm.global().removedCategory)
        vm.selectGlobalCategory("pizza"); advanceUntilIdle(); assertNull(vm.global().removedCategory)
    }

    @Test fun `inactive query cache evicts old queries instead of accumulating catalog results`() = runTest {
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        listOf("biryani", "pizza", "burger", "desserts", "bengali", "chinese", "biryani").forEach { vm.selectGlobalCategory(it); advanceUntilIdle() }
        coVerify(exactly = 2) { repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES, null) }
    }

    @Test fun `returning to ready query preserves its append error without another request`() = runTest {
        coEvery { repo.getDiscoveryPage("biryani", any(), null) } returns ApiResult.Success(page(listOf(dish(9)), "cursor"))
        coEvery { repo.getDiscoveryPage("biryani", any(), "cursor") } returns ApiResult.Error("Offline append")
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        vm.selectGlobalCategory("biryani"); advanceUntilIdle(); vm.loadMore(); advanceUntilIdle()
        vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        assertEquals("Offline append", vm.global().error); assertEquals(9L, vm.global().dishes.single().product.id)
        coVerify(exactly = 1) { repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES, "cursor") }
    }

    @Test fun `cached category does not inherit another category append retry operation`() = runTest {
        coEvery { repo.getDiscoveryPage("pizza", any(), null) } returns ApiResult.Success(page(listOf(dish(8)), partial = true))
        coEvery { repo.getDiscoveryPage("biryani", any(), null) } returns ApiResult.Success(page(listOf(dish(9)), "cursor"))
        coEvery { repo.getDiscoveryPage("biryani", any(), "cursor") } returns ApiResult.Error("Offline append")
        val vm = vm(); vm.ensureLoaded(OrderChannel.FOOD); advanceUntilIdle()
        vm.selectGlobalCategory("pizza"); advanceUntilIdle(); vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        vm.loadMore(); advanceUntilIdle(); vm.selectGlobalCategory("pizza"); advanceUntilIdle()
        vm.retry(); advanceUntilIdle()
        coVerify(exactly = 2) { repo.getDiscoveryPage("pizza", DiscoveryResultKind.DISHES, null) }
        assertEquals("pizza", vm.global().categoryKey)
    }

    @Test fun `combined Home reads each supported kind once and reuses both cached pages`() = runTest {
        val vm = vm()
        vm.ensureLoaded(OrderChannel.FOOD, combined = true)
        advanceUntilIdle()
        assertEquals(listOf(DiscoveryResultKind.RESTAURANTS, DiscoveryResultKind.DISHES), vm.global().visibleKinds)
        assertTrue(vm.global().allSectionsReady)
        assertEquals(9L, vm.global().section(DiscoveryResultKind.DISHES).dishes.single().product.id)
        vm.selectGlobalCategory("biryani"); advanceUntilIdle()
        vm.selectGlobalCategory("all"); advanceUntilIdle()
        repeat(4) { vm.ensureLoaded(OrderChannel.FOOD, combined = true) }
        vm.ensureLoaded(OrderChannel.MARKET, combined = true)
        vm.ensureLoaded(OrderChannel.FOOD, combined = true)
        advanceUntilIdle()
        DiscoveryResultKind.entries.forEach { kind ->
            coVerify(exactly = 1) { repo.getDiscoveryPage("all", kind, null) }
            coVerify(exactly = 1) { repo.getDiscoveryPage("biryani", kind, null) }
        }
        vm.selectGlobalCategory("chinese"); advanceUntilIdle()
        assertEquals(listOf(DiscoveryResultKind.RESTAURANTS), vm.global().visibleKinds)
        coVerify(exactly = 0) { repo.getDiscoveryPage("chinese", DiscoveryResultKind.DISHES, any()) }
    }

    @Test fun `combined pagination and retry stay independent and restore explicit depths`() = runTest {
        val restaurants = DiscoveryResultKind.RESTAURANTS
        val dishes = DiscoveryResultKind.DISHES
        val saved = SavedStateHandle()
        coEvery { repo.getDiscoveryPage("all", restaurants, null) } returns ApiResult.Success(page(cursor = "restaurant-cursor"))
        coEvery { repo.getDiscoveryPage("all", restaurants, "restaurant-cursor") } returns ApiResult.Success(page())
        coEvery { repo.getDiscoveryPage("all", dishes, null) } returns ApiResult.Success(page(listOf(dish(9), dish(8)), "dish-cursor"))
        coEvery { repo.getDiscoveryPage("all", dishes, "dish-cursor") } returnsMany listOf(ApiResult.Error("Offline dish page"), ApiResult.Success(page(listOf(dish(8), dish(7)))))
        val vm = vm(saved)
        vm.ensureLoaded(OrderChannel.FOOD, combined = true); advanceUntilIdle()
        vm.loadMore(dishes); vm.loadMore(dishes); advanceUntilIdle()
        assertEquals("Offline dish page", vm.global().section(dishes).error)
        assertNull(vm.global().section(restaurants).error)
        vm.loadMore(restaurants); advanceUntilIdle()
        vm.retry(dishes); advanceUntilIdle()
        assertEquals(listOf(9L, 8L, 7L), vm.global().section(dishes).dishes.map { it.product.id })
        assertFalse(vm.global().section(restaurants).hasNext)
        assertEquals(setOf("all|RESTAURANTS|2", "all|DISHES|2"), saved.get<ArrayList<String>>("globalFoodPages")!!.toSet())
        val restored = vm(saved)
        restored.ensureLoaded(OrderChannel.FOOD, combined = true); advanceUntilIdle()
        assertTrue(restored.global().allSectionsReady)
        assertEquals(listOf(9L, 8L, 7L), restored.global().section(dishes).dishes.map { it.product.id })
        coVerify(exactly = 2) { repo.getDiscoveryPage("all", restaurants, "restaurant-cursor") }
        coVerify(exactly = 3) { repo.getDiscoveryPage("all", dishes, "dish-cursor") }
    }

    @Test fun `companion failure leaves restaurant results ready and retries only dishes`() = runTest {
        val dishes = DiscoveryResultKind.DISHES
        coEvery { repo.getDiscoveryPage("all", dishes, null) } returnsMany listOf(ApiResult.Error("Offline"), ApiResult.Success(page(listOf(dish(9)))))
        val vm = vm()
        vm.ensureLoaded(OrderChannel.FOOD, combined = true); advanceUntilIdle()
        assertTrue(vm.global().section(DiscoveryResultKind.RESTAURANTS).ready)
        assertEquals("Offline", vm.global().section(dishes).error)
        vm.retry(dishes); vm.retry(dishes); advanceUntilIdle()
        assertTrue(vm.global().allSectionsReady)
        coVerify(exactly = 1) { repo.getDiscoveryPage("all", DiscoveryResultKind.RESTAURANTS, null) }
        coVerify(exactly = 2) { repo.getDiscoveryPage("all", dishes, null) }
    }

    @Test fun `stale companion results cannot cross category channel or account scope`() = runTest {
        val dishes = DiscoveryResultKind.DISHES
        val late = CompletableDeferred<ApiResult<DiscoveryPage>>()
        coEvery { repo.getDiscoveryPage("biryani", dishes, null) } coAnswers { withContext(NonCancellable) { late.await() } }
        val saved = SavedStateHandle()
        val vm = vm(saved)
        vm.ensureLoaded(OrderChannel.FOOD, combined = true, ownerId = "account-a"); advanceUntilIdle()
        vm.selectGlobalCategory("biryani"); runCurrent()
        vm.ensureLoaded(OrderChannel.MARKET, combined = true, ownerId = "account-a")
        vm.ensureLoaded(OrderChannel.FOOD, combined = true, ownerId = "account-b")
        late.complete(ApiResult.Success(page(listOf(dish(1))))); advanceUntilIdle()
        assertEquals("account-b", saved.get<String>("globalFoodOwner"))
        assertEquals("all", vm.global().categoryKey)
        assertEquals(9L, vm.global().section(dishes).dishes.single().product.id)
        coVerify(exactly = 2) { repo.getDiscoveryPage("all", dishes, null) }
    }

    @Test fun `disabled companion cancels the other kind and uses the legacy fallback once`() = runTest {
        val late = CompletableDeferred<ApiResult<DiscoveryPage>>()
        coEvery { repo.getDiscoveryPage("all", DiscoveryResultKind.RESTAURANTS, null) } coAnswers {
            withContext(NonCancellable) { late.await() }
        }
        coEvery { repo.getDiscoveryPage("all", DiscoveryResultKind.DISHES, null) } returns
            ApiResult.Error("Disabled", 404, "DISCOVERY_NOT_ENABLED")
        coEvery { repo.getStores(OrderChannel.FOOD) } returns ApiResult.Success(emptyList())
        coEvery { repo.getChannelCategories(OrderChannel.FOOD) } returns ApiResult.Success(emptyList())
        val vm = vm()
        vm.ensureLoaded(OrderChannel.FOOD, combined = true); runCurrent()
        late.complete(ApiResult.Success(page())); advanceUntilIdle()
        assertNull(vm.state.value.global)
        assertTrue(vm.state.value.resultsReady)
        coVerify(exactly = 1) { repo.getStores(OrderChannel.FOOD) }
        coVerify(exactly = 1) { repo.getChannelCategories(OrderChannel.FOOD) }
    }

    private fun category(key: String, default: DiscoveryResultKind = DiscoveryResultKind.DISHES,
        kinds: List<DiscoveryResultKind> = DiscoveryResultKind.entries) = DiscoveryCategory(key, key, "en", if (key == "all") "ALL" else "DISH_FAMILY", default, kinds, "EXPLICIT_PRODUCT_CLASSIFICATION")
    private fun dish(id: Long) = DiscoveryDish(Product(id, "Dish $id", null, BigDecimal("220.00"), 7, null, null, true,
        storeId = 1, storeName = "Merchant", orderChannel = OrderChannel.FOOD), BigDecimal("220.00"), "INR", "VARIANT", "Open", "AVAILABLE", false, true, 1)
    private fun page(dishes: List<DiscoveryDish> = emptyList(), cursor: String? = null, partial: Boolean = false) =
        DiscoveryPage(12, dishes, partial = partial, warningCodes = if (partial) listOf("STORE_AVAILABILITY_UNKNOWN") else emptyList(), hasNext = cursor != null, nextCursor = cursor)
}
