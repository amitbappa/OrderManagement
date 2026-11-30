package com.thinking.orderapplication.ui.navigation

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.test.platform.app.InstrumentationRegistry
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogScreen
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogUiState
import java.io.File
import java.math.BigDecimal
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class HomeDiscoveryTest {
    @get:Rule val rule = createComposeRule()

    @Test fun categoriesStayOnHomeUseReturnedMembershipAndKeepMarketIndependent() {
        val repository = Catalog()
        val vm = createViewModel(repository)
        val browsed = mutableListOf<OrderChannel>()
        val searches = mutableListOf<OrderChannel>()
        val carts = mutableListOf<OrderChannel>()
        rule.setContent {
            MaterialTheme {
                CustomerHomeDiscoveryRoute(
                    deliveryAddress = "Home · Park Street, Kolkata", onDeliveryAddress = {},
                    onBrowse = { browsed += it }, onSearch = { searches += it },
                    cartItemCount = 3, onCart = { carts += it }, imageBaseUrl = "https://example.invalid/",
                    onStore = {}, viewModel = vm,
                )
            }
        }
        rule.onNodeWithTag("home-food-category-Biryani").performClick().assertIsSelected()
        rule.onNodeWithTag("home-restaurant-1").assertExists()
        rule.onNodeWithTag("home-restaurant-2").assertDoesNotExist()
        assertTrue(browsed.isEmpty())
        rule.onNodeWithTag("home-food-category-Pizza").performClick().assertIsSelected()
        rule.onNodeWithTag("home-restaurant-2").assertExists()
        rule.onNodeWithTag("home-restaurant-1").assertDoesNotExist()
        rule.onNodeWithContentDescription("Market mode").performClick()
        rule.onNodeWithTag("home-discovery-status").assertDoesNotExist()
        rule.onNodeWithText("Vegetables").performClick()
        rule.onNodeWithContentDescription("Cart, 3 items").performClick()
        rule.onNodeWithText("Search groceries or products").performClick()
        rule.onNodeWithContentDescription("Food mode").performClick()
        rule.onNodeWithTag("home-food-category-Pizza").assertIsSelected()
        rule.onNodeWithTag("home-restaurant-2").assertExists()
        rule.onNodeWithTag("home-content").performScrollToIndex(1)
        rule.onNodeWithTag("home-food-categories").performScrollToNode(hasText("Indian"))
        rule.onNodeWithTag("home-food-category-Indian").performClick().assertIsSelected()
        rule.onNodeWithTag("home-restaurant-3").assertExists()
        // Explicit category selection reveals results; scroll to the search entry when needed.
        rule.onNodeWithTag("home-content").performScrollToIndex(0)
        rule.onNodeWithText("Search restaurants or dishes").performClick()
        rule.onNodeWithContentDescription("Cart, 3 items").performClick()
        rule.onNodeWithTag("home-content").performScrollToIndex(4) // sponsored follows the single Pizza result
        rule.onAllNodesWithText("View")[0].performClick()
        rule.runOnIdle {
            assertEquals(listOf(OrderChannel.MARKET, OrderChannel.FOOD), browsed)
            assertEquals(listOf(OrderChannel.MARKET, OrderChannel.FOOD), searches)
            assertEquals(searches, carts)
            assertEquals(1, repository.storeReads)
            assertEquals(1, repository.categoryReads)
        }
    }

    @Test fun existingMenuOpensDirectlyAndBackRestoresSelectionAndScroll() {
        val repository = Catalog(allBiryani = true)
        val vm = createViewModel(repository)
        var openedChannel: OrderChannel? = null
        rule.setContent {
            MaterialTheme {
                val nav = rememberNavController()
                NavHost(nav, startDestination = CustomerRoute.HOME) {
                    composable(CustomerRoute.HOME) {
                        CustomerHomeDiscoveryRoute(
                            deliveryAddress = "Park Street", onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                            cartItemCount = 0, onCart = {}, imageBaseUrl = "https://example.invalid/", viewModel = vm,
                            onStore = { store ->
                                openedChannel = store.orderChannel
                                nav.navigate(CustomerRoute.storeCatalog(store.orderChannel, store.id))
                            },
                        )
                    }
                    composable(
                        CustomerRoute.STORE_CATALOG,
                        listOf(navArgument("orderChannel") { type = NavType.StringType }, navArgument(CustomerRoute.STORE_ID) { type = NavType.LongType }),
                    ) { entry ->
                        StoreCatalogScreen(
                            state = StoreCatalogUiState(isLoading = false, store = restaurant(entry.arguments!!.getLong(CustomerRoute.STORE_ID))),
                            imageBaseUrl = "https://example.invalid/", onBack = { nav.popBackStack() }, backLabel = "Back",
                            onProductClick = {}, onCartClick = {}, onCategorySelected = {}, onRetry = {}, onLoadMore = {},
                        )
                    }
                }
            }
        }
        rule.onNodeWithTag("home-food-category-Biryani").performClick()
        val list = rule.onNodeWithTag("home-content")
        list.performScrollToIndex(10)
        val position = scrollPosition()
        rule.onNodeWithText("Restaurant 5").performClick()
        rule.onNodeWithText("Back").assertIsDisplayed()
        rule.onNodeWithTag("home-content").assertDoesNotExist()
        assertEquals(OrderChannel.FOOD, openedChannel)
        rule.onNodeWithText("Back").performClick()
        assertEquals(position, scrollPosition(), 0.01f)
        list.performScrollToIndex(1)
        rule.onNodeWithTag("home-food-category-Biryani").assertIsSelected()
        rule.runOnIdle { assertEquals(1, repository.storeReads); assertEquals(1, repository.categoryReads) }
    }

    @Test fun savedRecreationWaitsForDataBeforeRestoringResultAnchor() {
        val repository = Catalog(allBiryani = true)
        val savedState = SavedStateHandle()
        var vm by mutableStateOf(createViewModel(repository, savedState))
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            MaterialTheme {
                CustomerHomeDiscoveryRoute(
                    deliveryAddress = "Park Street", onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                    cartItemCount = 0, onCart = {}, imageBaseUrl = "https://example.invalid/", onStore = {}, viewModel = vm,
                )
            }
        }
        rule.onNodeWithTag("home-food-category-Biryani").performClick()
        rule.onNodeWithTag("home-content").performScrollToIndex(15)
        val position = scrollPosition()
        val stores = CompletableDeferred<ApiResult<List<Store>>>()
        val categories = CompletableDeferred<ApiResult<List<Category>>>()
        rule.runOnIdle {
            repository.storeResponse = { stores.await() }
            repository.categoryResponse = { categories.await() }
            vm = HomeDiscoveryViewModel(repository, savedState)
        }
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithTag("home-discovery-loading").assertExists()
        rule.runOnIdle {
            stores.complete(ApiResult.Success((1L..12L).map(::restaurant)))
            // A display-case change is the same query and must not reset the saved anchor.
            categories.complete(ApiResult.Success((1L..12L).map { menuSection(100 + it, it, "biryani") }))
        }
        rule.waitForIdle()
        assertEquals(position, scrollPosition(), 0.01f)
        rule.onNodeWithTag("home-content").performScrollToIndex(1)
        rule.onNodeWithTag("home-food-category-Biryani").assertIsSelected()
        rule.runOnIdle { assertEquals(2, repository.storeReads); assertEquals(2, repository.categoryReads) }
    }

    @Test fun loadingFailureRetryEmptyAndUnsupportedRemainInline() {
        val repository = Catalog()
        val response = CompletableDeferred<ApiResult<List<Store>>>()
        repository.storeResponse = { response.await() }
        val vm = createViewModel(repository)
        rule.setContent {
            MaterialTheme {
                CustomerHomeDiscoveryRoute(
                    deliveryAddress = "Park Street", onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                    cartItemCount = 0, onCart = {}, imageBaseUrl = "https://example.invalid/", onStore = {}, viewModel = vm,
                )
            }
        }
        rule.onNodeWithTag("home-discovery-loading").assertExists()
        rule.onNodeWithContentDescription("Food mode").assertIsDisplayed()
        rule.runOnIdle { response.complete(ApiResult.Error("Offline catalog")) }
        rule.onNodeWithText("Offline catalog").assertExists()
        rule.runOnIdle { repository.storeResponse = { ApiResult.Success(emptyList()) } }
        rule.onNodeWithText("Retry").performClick()
        rule.onNodeWithText("No restaurants are available.").assertExists()
        rule.onNodeWithTag("home-food-category-Biryani").performClick().assertIsSelected()
        rule.onNodeWithText("No restaurants with this menu section are available. Choose All to explore restaurants.").assertExists()
        rule.onNodeWithContentDescription("Market mode").assertIsDisplayed()
        rule.runOnIdle { assertEquals(2, repository.storeReads); assertEquals(1, repository.categoryReads) }
    }

    @Test fun FoodDiscoveryFitsNarrowScreenAtLargeFont() {
        val vm = createViewModel(Catalog())
        rule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                    Box(Modifier.width(320.dp)) {
                        CustomerHomeDiscoveryRoute(
                            deliveryAddress = "Home · Park Street, Kolkata", onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                            cartItemCount = 0, onCart = {}, imageBaseUrl = "https://example.invalid/", onStore = {}, viewModel = vm,
                        )
                    }
                }
            }
        }
        rule.onNodeWithContentDescription("Food mode").assertIsDisplayed()
        rule.onNodeWithContentDescription("Market mode").assertIsDisplayed()
        rule.onNodeWithTag("home-content").performScrollToIndex(1)
        rule.onNodeWithTag("home-food-category-Biryani").performClick().assertIsSelected()
        rule.onNodeWithText("Restaurants with a “Biryani” menu section").assertExists()
        rule.onNodeWithTag("home-content").captureToImage().asAndroidBitmap().let { bitmap ->
            val directory = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null)!!
            File(directory, "home-discovery-narrow-large-font.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun completeFailureShowsOneRetryWithoutEmptyOrAvailabilityClaims() {
        val repository = Catalog().apply {
            storeResponse = { ApiResult.Error("Stores offline") }
            categoryResponse = { ApiResult.Error("Categories offline") }
        }
        val vm = createViewModel(repository)
        home(vm)
        rule.onNodeWithText("Stores offline").assertExists()
        assertEquals(1, rule.onAllNodesWithText("Retry").fetchSemanticsNodes().size)
        rule.onNodeWithText("No restaurants are available.").assertDoesNotExist()
        rule.onNodeWithText("Menu categories could not be loaded. All restaurants are still available.").assertDoesNotExist()
        rule.onNodeWithTag("home-restaurant-1").assertDoesNotExist()
        rule.runOnIdle {
            repository.storeResponse = { ApiResult.Success(listOf(restaurant(1))) }
            repository.categoryResponse = { ApiResult.Success(listOf(menuSection(101, 1, "Pizza"))) }
        }
        rule.onNodeWithText("Retry").performClick()
        rule.onNodeWithTag("home-restaurant-1").assertExists()
        rule.onNodeWithText("Retry").assertDoesNotExist()
        rule.runOnIdle { assertEquals(2, repository.storeReads); assertEquals(2, repository.categoryReads) }
    }

    @Test fun partialFailureKeepsRestaurantsAndRetriesOnlyMissingCategories() {
        val repository = Catalog().apply { categoryResponse = { ApiResult.Error("Menu metadata offline") } }
        val vm = createViewModel(repository)
        home(vm)
        rule.onNodeWithTag("home-restaurant-1").assertExists()
        rule.onNodeWithText("Some information could not be loaded. Showing available results.").assertExists()
        assertEquals(1, rule.onAllNodesWithText("Retry").fetchSemanticsNodes().size)
        rule.runOnIdle { repository.categoryResponse = { ApiResult.Success(listOf(menuSection(303, 3, "Indian"))) } }
        rule.onNodeWithText("Retry").performClick()
        rule.onNodeWithText("Retry").assertDoesNotExist()
        rule.onNodeWithTag("home-content").performScrollToIndex(1)
        rule.onNodeWithTag("home-food-categories").performScrollToNode(hasText("Indian"))
        rule.onNodeWithTag("home-food-category-Indian").performClick().assertIsSelected()
        rule.onNodeWithTag("home-restaurant-3").assertExists()
        rule.onNodeWithTag("home-restaurant-1").assertDoesNotExist()
        // A partial refresh can temporarily remove every linked category. Keep the active
        // query's chip until a successful metadata response establishes removal.
        rule.runOnIdle {
            repository.storeResponse = { ApiResult.Success(emptyList()) }
            repository.categoryResponse = { ApiResult.Error("Menu metadata offline") }
            vm.refresh()
        }
        rule.onNodeWithTag("home-food-category-Indian").assertIsSelected()
        rule.runOnIdle { repository.categoryResponse = { ApiResult.Success(emptyList()) } }
        rule.onNodeWithText("Retry").performClick()
        rule.onNodeWithTag("home-food-all").assertIsSelected()
        rule.onNodeWithTag("home-food-category-Indian").assertDoesNotExist()
        rule.onNodeWithText("No restaurants are available.").assertExists()
        rule.runOnIdle { assertEquals(2, repository.storeReads); assertEquals(4, repository.categoryReads) }
    }

    @Test fun removedSelectedCategoryFallsBackToAllWithNoticeAcrossModes() {
        val repository = Catalog()
        val vm = createViewModel(repository)
        home(vm)
        selectIndian()
        rule.runOnIdle {
            repository.categoryResponse = { ApiResult.Success(listOf(menuSection(202, 2, "Pizza"))) }
            vm.refresh()
        }
        rule.onNodeWithTag("home-food-all").assertIsSelected()
        rule.onNodeWithTag("home-food-category-Indian").assertDoesNotExist()
        rule.onNodeWithText("“Indian” was unavailable. Switched to All.").assertExists()
        rule.onNodeWithTag("home-restaurant-1").assertExists()
        rule.onNodeWithContentDescription("Market mode").performClick()
        rule.onNodeWithTag("home-discovery-status").assertDoesNotExist()
        rule.onNodeWithContentDescription("Food mode").performClick()
        rule.onNodeWithTag("home-food-all").assertIsSelected()
        rule.runOnIdle { assertEquals(2, repository.storeReads); assertEquals(2, repository.categoryReads) }
    }

    @Test fun removedCategoryDuringSavedRestorationHighlightsAllRatherThanInvalidQuery() {
        val repository = Catalog()
        val saved = SavedStateHandle()
        var vm by mutableStateOf(createViewModel(repository, saved))
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            MaterialTheme {
                CustomerHomeDiscoveryRoute(
                    deliveryAddress = "Park Street", onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                    cartItemCount = 0, onCart = {}, imageBaseUrl = "https://example.invalid/", onStore = {}, viewModel = vm,
                )
            }
        }
        selectIndian()
        rule.runOnIdle {
            repository.categoryResponse = { ApiResult.Success(listOf(menuSection(202, 2, "Pizza"))) }
            vm = HomeDiscoveryViewModel(repository, saved)
        }
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithTag("home-food-all").assertIsSelected()
        rule.onNodeWithText("“Indian” was unavailable. Switched to All.").assertExists()
        rule.onNodeWithTag("home-restaurant-1").assertExists()
        rule.runOnIdle { assertNull(vm.state.value.selectedCategory) }
    }

    @Test fun storeFailureAndRetryPreserveSavedOffsetAndIndependentMarketScroll() =
        restoreThroughFailure(storeFails = true)

    @Test fun categoryFailureAndRetryPreserveSavedOffsetAndIndependentMarketScroll() =
        restoreThroughFailure(storeFails = false)

    @Test fun deletedAnchorClampsSafelyAfterSuccessfulRetry() =
        restoreThroughFailure(storeFails = true, remainingCount = 2)

    private fun restoreThroughFailure(storeFails: Boolean, remainingCount: Int = 12) {
        val repository = Catalog(allBiryani = true)
        val saved = SavedStateHandle()
        var vm by mutableStateOf(createViewModel(repository, saved))
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            MaterialTheme {
                CustomerHomeDiscoveryRoute(
                    deliveryAddress = "Park Street", onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                    cartItemCount = 0, onCart = {}, imageBaseUrl = "https://example.invalid/", onStore = {}, viewModel = vm,
                )
            }
        }
        rule.onNodeWithTag("home-food-category-Biryani").performClick()
        val list = rule.onNodeWithTag("home-content")
        list.performScrollToIndex(15)
        list.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 37f) }
        rule.waitForIdle()
        val position = scrollPosition()
        rule.runOnIdle {
            if (storeFails) repository.storeResponse = { ApiResult.Error("Retry catalog") }
            else repository.categoryResponse = { ApiResult.Error("Retry catalog") }
            vm = HomeDiscoveryViewModel(repository, saved)
        }
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Retry catalog").assertExists()
        // Save/recreate once more while failed: the temporary list must not consume the anchor.
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Retry catalog").assertExists()
        val stores = CompletableDeferred<ApiResult<List<Store>>>()
        val categories = CompletableDeferred<ApiResult<List<Category>>>()
        rule.runOnIdle {
            if (storeFails) repository.storeResponse = { stores.await() }
            else repository.categoryResponse = { categories.await() }
        }
        rule.onNodeWithText("Retry").performClick()
        rule.onNodeWithTag("home-discovery-loading").assertExists()
        rule.runOnIdle { vm.retry(); vm.refresh() } // In-flight requests must not overlap.
        rule.onNodeWithContentDescription("Market mode").performClick()
        list.performScrollToIndex(1)
        val marketPosition = scrollPosition()
        rule.runOnIdle {
            stores.complete(ApiResult.Success((1L..remainingCount.toLong()).map(::restaurant)))
            categories.complete(ApiResult.Success((1L..remainingCount.toLong()).map { menuSection(100 + it, it, "Biryani") }))
        }
        rule.onNodeWithTag("home-discovery-status").assertDoesNotExist()
        rule.onNodeWithContentDescription("Food mode").performClick()
        if (remainingCount == 12) {
            assertEquals(position, scrollPosition(), 0.01f)
        } else {
            val range = list.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
            assertTrue(range.value().isFinite())
            assertTrue(range.value() <= range.maxValue())
            assertTrue(range.value() < position)
        }
        rule.onNodeWithContentDescription("Market mode").performClick()
        assertEquals(marketPosition, scrollPosition(), 0.01f)
        rule.onNodeWithContentDescription("Food mode").performClick()
        list.performScrollToIndex(1)
        rule.onNodeWithTag("home-food-category-Biryani").assertIsSelected()
        rule.runOnIdle {
            assertEquals(if (storeFails) 3 else 2, repository.storeReads)
            assertEquals(if (storeFails) 2 else 3, repository.categoryReads)
        }
    }

    private fun selectIndian() {
        rule.onNodeWithTag("home-content").performScrollToIndex(1)
        rule.onNodeWithTag("home-food-categories").performScrollToNode(hasText("Indian"))
        rule.onNodeWithTag("home-food-category-Indian").performClick().assertIsSelected()
    }

    private fun home(vm: HomeDiscoveryViewModel) {
        rule.setContent {
            MaterialTheme {
                CustomerHomeDiscoveryRoute(
                    deliveryAddress = "Park Street", onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                    cartItemCount = 0, onCart = {}, imageBaseUrl = "https://example.invalid/", onStore = {}, viewModel = vm,
                )
            }
        }
    }

    private fun createViewModel(repository: Catalog, saved: SavedStateHandle = SavedStateHandle()): HomeDiscoveryViewModel {
        lateinit var vm: HomeDiscoveryViewModel
        rule.runOnIdle { vm = HomeDiscoveryViewModel(repository, saved) }
        return vm
    }

    private fun scrollPosition() = rule.onNodeWithTag("home-content").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    private class Catalog(allBiryani: Boolean = false) : StoreRepository {
        override suspend fun getDiscoveryMetadata(locale: String) = com.thinking.orderapplication.domain.common.ApiResult.Error("Disabled", 404, "DISCOVERY_NOT_ENABLED")
        override suspend fun getDiscoveryPage(categoryKey: String, kind: com.thinking.orderapplication.domain.model.DiscoveryResultKind, cursor: String?) = error("Legacy must not load global pages")

        var storeReads = 0
        var categoryReads = 0
        var storeResponse: suspend () -> ApiResult<List<Store>> = { ApiResult.Success((1L..12L).map(::restaurant)) }
        var categoryResponse: suspend () -> ApiResult<List<Category>> = {
            ApiResult.Success(if (allBiryani) (1L..12L).map { menuSection(100 + it, it, "Biryani") }
                else listOf(menuSection(101, 1, "Biryani"), menuSection(202, 2, "Pizza"), menuSection(303, 3, "Indian")))
        }
        override suspend fun getStores(channel: OrderChannel): ApiResult<List<Store>> {
            check(channel == OrderChannel.FOOD)
            storeReads++
            return storeResponse()
        }
        override suspend fun getChannelCategories(channel: OrderChannel): ApiResult<List<Category>> {
            check(channel == OrderChannel.FOOD)
            categoryReads++
            return categoryResponse()
        }
        override suspend fun getStore(storeId: Long, channel: OrderChannel) = ApiResult.Success(restaurant(storeId))
        override suspend fun getCategories(storeId: Long, channel: OrderChannel) = ApiResult.Success(emptyList<Category>())
    }

    companion object {
        private fun restaurant(id: Long) = Store(
            id, "R$id", "Restaurant $id", StoreType.RESTAURANT, "RESTAURANT", null, null, true, true,
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 10, null, null, OrderChannel.FOOD,
        )
        private fun menuSection(id: Long, storeId: Long, name: String) = Category(
            id, storeId, "Restaurant $storeId", name, null, null, 0, true, null, null, OrderChannel.FOOD,
        )
    }
}
