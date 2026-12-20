package com.thinking.orderapplication.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.ui.product.details.ProductDetailsScreen
import com.thinking.orderapplication.ui.product.details.ProductDetailsUiState
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogScreen
import com.thinking.orderapplication.ui.store.catalog.StoreCatalogUiState
import java.math.BigDecimal
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Controlled repositories + existing presentation/navigation: no authenticated commerce claims. */
class GlobalHomeDiscoveryTest {
    @get:Rule val rule = createComposeRule()
    private fun vm(repo: Catalog, saved: SavedStateHandle = SavedStateHandle()): HomeDiscoveryViewModel {
        lateinit var vm: HomeDiscoveryViewModel
        rule.runOnIdle { vm = HomeDiscoveryViewModel(repo, saved) }
        return vm
    }
    @Composable private fun Home(vm: HomeDiscoveryViewModel, onProduct: (Product) -> Unit = {}, onStore: (Store) -> Unit = {}, cart: (OrderChannel) -> Unit = {}, search: (OrderChannel) -> Unit = {}) {
        CustomerHomeDiscoveryRoute(deliveryAddress = "Home · Park Street, Kolkata", onDeliveryAddress = {}, onBrowse = {}, onSearch = search,
            cartItemCount = 3, onCart = cart, imageBaseUrl = "https://example.invalid/", onStore = onStore, onProduct = onProduct, viewModel = vm)
    }
    private fun select(key: String) {
        rule.onNodeWithTag("home-content").performScrollToIndex(1)
        rule.onNodeWithTag("home-global-categories").performScrollToNode(hasTestTag("global-category-$key"))
        rule.onNodeWithTag("global-category-$key").performClick().assertIsSelected()
    }
    private fun position() = rule.onNodeWithTag("home-content").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    @Test fun metadataCategoryKindSwitchAndMarketCartSearchRemainIndependent() {
        val repo = Catalog(); val vm = vm(repo); val carts = mutableListOf<OrderChannel>(); val searches = mutableListOf<OrderChannel>()
        rule.setContent { MaterialTheme { Home(vm, cart = { carts += it }, search = { searches += it }) } }
        select("biryani")
        rule.onNodeWithTag("global-kind-DISHES").assertIsSelected()
        rule.onNodeWithTag("global-dish-120").assertExists()
        rule.onNodeWithTag("global-kind-RESTAURANTS").performClick().assertIsSelected()
        rule.onNodeWithTag("global-store-12").assertExists()
        rule.onNodeWithTag("global-category-biryani").assertIsSelected()
        rule.onNodeWithTag("global-kind-DISHES").performClick()
        rule.onNodeWithContentDescription("Cart, 3 items").performClick()
        rule.onNodeWithContentDescription("Market mode").performClick()
        rule.onNodeWithTag("home-result-kinds").assertDoesNotExist()
        rule.onNodeWithContentDescription("Cart, 3 items").performClick()
        rule.onNodeWithText("Search groceries or products").performClick()
        rule.onNodeWithContentDescription("Food mode").performClick()
        rule.onNodeWithTag("global-category-biryani").assertIsSelected()
        rule.onNodeWithTag("global-kind-DISHES").assertIsSelected()
        rule.onNodeWithTag("home-content").performScrollToIndex(0)
        rule.onNodeWithText("Search restaurants or dishes").performClick()
        rule.runOnIdle { assertEquals(listOf(OrderChannel.FOOD, OrderChannel.MARKET), carts); assertEquals(listOf(OrderChannel.MARKET, OrderChannel.FOOD), searches); assertEquals(1, repo.reads.count { it == "biryani|DISHES|null" }) }
    }

    @Test fun dishesShowServerPriceMerchantAndConservativeAvailability() {
        val repo = Catalog().apply { partial = true }
        val vm = vm(repo, SavedStateHandle(mapOf("globalFoodCategory" to "biryani")))
        rule.setContent { MaterialTheme { Home(vm) } }
        rule.onNodeWithTag("home-content").performScrollToIndex(3)
        rule.onAllNodesWithText("Restaurant 12").onFirst().assertExists()
        rule.onAllNodesWithText("INR 220.00").onFirst().assertExists()
        rule.onAllNodesWithText("Restaurant availability unknown").onFirst().assertExists()
        rule.onAllNodesWithText("Regular · Stock: 7 · Active options: 3").onFirst().assertExists()
        rule.onAllNodesWithText("Add to cart", ignoreCase = true).assertCountEquals(0)
    }

    @Test fun modernFoodKeepsTheCategoryAndFeedPositionAcrossResultStates() {
        val repo = Catalog()
        val pending = CompletableDeferred<ApiResult<DiscoveryPage>>()
        repo.pizzaResult = pending
        val vm = vm(repo)
        rule.setContent {
            MaterialTheme {
                CustomerHomeDiscoveryRoute(
                    deliveryAddress = "Home · Synthetic Demo Drop-off",
                    onDeliveryAddress = {}, onBrowse = {}, onSearch = {}, cartItemCount = 0, onCart = {},
                    imageBaseUrl = "", onStore = {}, viewModel = vm, onFoodOrderHistory = {}, onFoodUpdates = {},
                )
            }
        }
        val feed = rule.onNodeWithTag("home-content")
        val row = rule.onNodeWithTag("home-global-categories")
        feed.performScrollToNode(hasTestTag("global-store-12"))
        rule.onNodeWithTag("global-store-12").assertExists()
        val horizontal = row.fetchSemanticsNode().config[SemanticsProperties.HorizontalScrollAxisRange].value()
        val vertical = position()
        rule.onNodeWithTag("global-category-pizza").performClick().assertIsSelected()
        rule.onNodeWithTag("global-loading-RESTAURANTS").assertIsDisplayed()
        assertEquals(vertical, position(), 0.01f)
        pending.complete(ApiResult.Error("Fixture catalog is offline"))
        rule.onNodeWithTag("global-error-RESTAURANTS").assertIsDisplayed()
        rule.runOnIdle {
            repo.pizzaResult = CompletableDeferred(ApiResult.Success(DiscoveryPage(
                12, dishes = emptyList(), restaurants = emptyList(), partial = false,
                warningCodes = emptyList(), hasNext = false, nextCursor = null,
            )))
        }
        rule.onNodeWithTag("global-retry-RESTAURANTS").performClick()
        rule.onNodeWithTag("global-retry-DISHES").performClick()
        rule.onNodeWithTag("global-error-RESTAURANTS").assertDoesNotExist()
        rule.onNodeWithTag("global-error-DISHES").assertDoesNotExist()
        rule.onAllNodesWithText("No matching results.").onFirst().assertIsDisplayed()
        rule.onNodeWithTag("global-category-pizza").assertIsSelected()
        assertEquals(horizontal, row.fetchSemanticsNode().config[SemanticsProperties.HorizontalScrollAxisRange].value(), 0.01f)
        assertEquals(vertical, position(), 0.01f)
        rule.onNodeWithTag("global-category-all").performClick()
        rule.onNodeWithTag("global-store-12").assertExists()
    }

    @Test fun foodV11ShowsBothSupportedShelvesWithExactlyOneReadPerKind() {
        val repo = Catalog()
        val vm = vm(repo, SavedStateHandle(mapOf("globalFoodCategory" to "biryani")))
        val opened = mutableListOf<Long>()
        rule.setContent {
            MaterialTheme {
                CustomerHomeDiscoveryRoute(
                    deliveryAddress = "Home · Synthetic Demo Drop-off",
                    onDeliveryAddress = {}, onBrowse = {}, onSearch = {}, cartItemCount = 0, onCart = {},
                    imageBaseUrl = "https://example.invalid/", onStore = {},
                    onProduct = { opened += it.id }, viewModel = vm, onFoodOrderHistory = {},
                )
            }
        }

        val list = rule.onNodeWithTag("home-content")
        list.performScrollToNode(hasTestTag("home-global-categories"))
        rule.onNodeWithTag("food-category-art-biryani", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("global-category-biryani").assertIsSelected()
        rule.onNodeWithTag("home-result-kinds").assertDoesNotExist()
        list.performScrollToNode(hasText("Explore Restaurants"))
        rule.onNodeWithText("Explore Restaurants").assertIsDisplayed()
        list.performScrollToNode(hasTestTag("global-store-12"))
        rule.onNodeWithTag("global-store-12").assertIsDisplayed()
        list.performScrollToNode(hasTestTag("global-dish-120"))
        list.performScrollToNode(hasText("Explore Dishes"))
        rule.onNodeWithText("Explore Dishes").assertIsDisplayed()
        list.performScrollToNode(hasTestTag("global-dish-120"))
        rule.onAllNodesWithText("INR 220.00").onFirst().assertExists()
        rule.onAllNodesWithText("No image").onFirst().assertExists()
        rule.onAllNodesWithText("Add to cart", ignoreCase = true).assertCountEquals(0)
        rule.onNodeWithText("Biryani 120").performClick()
        rule.runOnIdle {
            assertEquals(listOf(120L), opened)
            assertEquals(setOf("biryani|DISHES|null", "biryani|RESTAURANTS|null"), repo.reads.toSet())
            assertEquals(2, repo.reads.size)
        }
    }

    @Test fun modernFoodRestoresSecondPageDishAnchorAcrossProcessStateRecreation() {
        val repo = Catalog()
        val saved = SavedStateHandle(mapOf("globalFoodCategory" to "biryani"))
        var vm by mutableStateOf(vm(repo, saved))
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            CustomerHomeDiscoveryRoute(
                deliveryAddress = "Home · Synthetic Demo Drop-off", onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                cartItemCount = 0, onCart = {}, imageBaseUrl = "", onStore = {}, viewModel = vm,
                onFoodOrderHistory = {}, onFoodUpdates = {},
            )
        }
        val feed = rule.onNodeWithTag("home-content")
        feed.performScrollToNode(hasTestTag("global-load-more-DISHES"))
        rule.onNodeWithTag("global-load-more-DISHES").performClick()
        feed.performScrollToNode(hasTestTag("global-dish-108"))
        val bounds = rule.onNodeWithTag("global-dish-108").fetchSemanticsNode().boundsInRoot
        rule.runOnIdle { repo.failCursor = true; vm = HomeDiscoveryViewModel(repo, saved) }
        restoration.emulateSavedInstanceStateRestore()
        feed.performScrollToNode(hasTestTag("global-retry-DISHES"))
        rule.runOnIdle { repo.failCursor = false }
        rule.onNodeWithTag("global-retry-DISHES").performClick()
        rule.waitForIdle()
        assertEquals(bounds, rule.onNodeWithTag("global-dish-108").fetchSemanticsNode().boundsInRoot)
        rule.runOnIdle {
            assertTrue(vm.state.value.global!!.allSectionsReady)
            assertEquals(2, repo.reads.count { it == "biryani|RESTAURANTS|null" })
        }
    }

    @Test fun combinedFoodCardsAndSingleKindCategoryRemainAccessibleAtLargeRtlFont() {
        val repo = Catalog()
        val vm = vm(repo)
        val opened = mutableListOf<Long>()
        rule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, 2f),
                LocalLayoutDirection provides LayoutDirection.Rtl,
            ) {
                Box(Modifier.width(320.dp)) {
                    CustomerHomeDiscoveryRoute(
                        deliveryAddress = "Home · Synthetic Demo Drop-off", onDeliveryAddress = {}, onBrowse = {},
                        onSearch = {}, cartItemCount = 0, onCart = {}, imageBaseUrl = "", onStore = {},
                        onProduct = { opened += it.id }, viewModel = vm, onFoodOrderHistory = {}, onFoodUpdates = {},
                    )
                }
            }
        }
        val feed = rule.onNodeWithTag("home-content")
        feed.performScrollToNode(hasText("Explore Restaurants"))
        rule.onNodeWithText("Explore Restaurants").assertIsDisplayed()
        feed.performScrollToNode(hasText("Explore Dishes"))
        rule.onNodeWithText("Explore Dishes").assertIsDisplayed()
        feed.performScrollToNode(hasTestTag("global-dish-120"))
        rule.onNodeWithTag("global-dish-120").assertIsDisplayed()
        rule.onNodeWithText("Biryani 120").assertHasClickAction().performClick()
        rule.runOnIdle { assertEquals(listOf(120L), opened) }
        feed.performScrollToNode(hasTestTag("home-global-categories"))
        rule.onNodeWithTag("home-global-categories").performScrollToNode(hasTestTag("global-category-chinese"))
        rule.onNodeWithTag("global-category-chinese").performClick().assertIsSelected()
        feed.performScrollToNode(hasText("Explore Restaurants"))
        rule.onNodeWithText("Explore Restaurants").assertIsDisplayed()
        rule.runOnIdle {
            assertEquals(listOf(DiscoveryResultKind.RESTAURANTS), vm.state.value.global!!.visibleKinds)
            assertFalse(repo.reads.any { it.startsWith("chinese|DISHES") })
        }
    }

    @Test fun explicitPaginationAppendFailureRetryAndPromotions() {
        val repo = Catalog().apply { failCursor = true }; val vm = vm(repo)
        rule.setContent { MaterialTheme { Home(vm) } }
        select("biryani")
        rule.onNodeWithTag("home-content").performScrollToIndex(6) // sponsored remains between result groups
        rule.onAllNodesWithText("Sponsored").onFirst().assertExists()
        rule.onNodeWithTag("home-content").performScrollToNode(hasTestTag("global-load-more"))
        rule.onNodeWithTag("global-load-more").performClick()
        rule.onNodeWithTag("global-load-more").assertExists()
        rule.runOnIdle { repo.failCursor = false }
        rule.onNodeWithTag("global-load-more").performClick()
        rule.onNodeWithTag("home-content").performScrollToNode(hasTestTag("global-dish-108"))
        rule.onNodeWithTag("global-dish-108").assertExists()
        rule.runOnIdle { assertEquals(2, repo.reads.count { it.endsWith("|page2") }) }
    }

    @Test fun selectedCategoryAndAnchorSurviveProductAndRestaurantDetailsBack() {
        val repo = Catalog(); val vm = vm(repo)
        var opened: Product? = null
        rule.setContent {
            MaterialTheme {
                val nav = rememberNavController()
                NavHost(nav, startDestination = "home") {
                    composable("home") { Home(vm, onProduct = { opened = it; nav.navigate("product/${it.id}") }, onStore = { nav.navigate("store/${it.id}") }) }
                    composable("product/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                        ProductDetailsScreen(imageBaseUrl = "https://example.invalid/", state = ProductDetailsUiState(isLoading = false, product = opened),
                            onBack = { nav.popBackStack() }, onRetry = {}, onDecreaseQuantity = {}, onIncreaseQuantity = {}, onAddToCart = {},
                            onSelectVariant = {}, onViewCart = {}, onOpenWishlist = {}, wishlistContent = { _, _ -> }, reviewsContent = {})
                    }
                    composable("store/{id}", listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                        StoreCatalogScreen(state = StoreCatalogUiState(isLoading = false, store = restaurant(entry.arguments!!.getLong("id"))), imageBaseUrl = "https://example.invalid/",
                            onBack = { nav.popBackStack() }, onProductClick = {}, onCartClick = {}, onCategorySelected = {}, onRetry = {}, onLoadMore = {}, backLabel = "Back")
                    }
                }
            }
        }
        select("biryani")
        rule.onNodeWithTag("home-content").performScrollToNode(hasTestTag("global-dish-117"))
        val position = position()
        rule.onNodeWithTag("global-dish-117").performClick()
        rule.onNodeWithText("Product details").assertIsDisplayed()
        rule.runOnIdle { assertEquals(117L, opened!!.id); assertEquals(OrderChannel.FOOD, opened!!.orderChannel) }
        rule.onNodeWithText("Back").performClick()
        assertEquals(position, position(), 0.01f)
        select("bengali")
        rule.onNodeWithTag("global-kind-RESTAURANTS").assertIsSelected()
        rule.onNodeWithTag("home-content").performScrollToIndex(3)
        rule.onNodeWithTag("global-store-12").performClick()
        rule.onNodeWithText("Back").performClick()
        rule.onNodeWithTag("home-content").performScrollToIndex(1)
        rule.onNodeWithTag("global-category-bengali").assertIsSelected()
        select("chinese")
        rule.onNodeWithTag("global-kind-DISHES").assertDoesNotExist()
    }

    @Test fun savedSecondPageAnchorSurvivesFailureAndRetry() {
        val repo = Catalog(); val saved = SavedStateHandle(mapOf("globalFoodCategory" to "biryani"))
        var vm by mutableStateOf(vm(repo, saved)); val restoration = StateRestorationTester(rule)
        restoration.setContent { MaterialTheme { Home(vm) } }
        rule.onNodeWithTag("home-content").performScrollToNode(hasTestTag("global-load-more"))
        rule.onNodeWithTag("global-load-more").performClick()
        rule.onNodeWithTag("home-content").performScrollToIndex(20)
        val anchor = position()
        rule.runOnIdle { repo.failCursor = true; vm = HomeDiscoveryViewModel(repo, saved) }
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithTag("global-error").assertExists()
        rule.runOnIdle { assertFalse(vm.state.value.global!!.ready); repo.failCursor = false }
        rule.onNodeWithText("Retry").performClick()
        rule.waitForIdle()
        assertEquals(anchor, position(), 0.01f)
        rule.runOnIdle { assertTrue(vm.state.value.global!!.ready) }
    }

    @Test fun compactHeaderAndKindControlFitNarrowLargeFontRtl() {
        val repo = Catalog(); val vm = vm(repo)
        rule.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f), LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.width(320.dp)) { Home(vm) }
                }
            }
        }
        rule.onNodeWithContentDescription("Food mode").assertIsDisplayed()
        rule.onNodeWithContentDescription("Market mode").assertIsDisplayed()
        rule.onNodeWithContentDescription("Cart, 3 items").assertIsDisplayed()
        rule.onNodeWithTag("home-content").performScrollToIndex(1)
        rule.onNodeWithTag("global-kind-DISHES").assertIsDisplayed().performClick().assertIsSelected()
        rule.onNodeWithTag("global-kind-RESTAURANTS").assertIsDisplayed().performClick().assertIsSelected()
    }

    private class Catalog : StoreRepository {
        var partial = false
        var failCursor = false
        var pizzaResult: CompletableDeferred<ApiResult<DiscoveryPage>>? = null
        val reads = mutableListOf<String>()
        override suspend fun getDiscoveryMetadata(locale: String) = ApiResult.Success(DiscoveryMetadata(12,
            listOf(category("all", DiscoveryResultKind.RESTAURANTS), category("biryani"), category("pizza"), category("bengali", DiscoveryResultKind.RESTAURANTS), category("chinese", DiscoveryResultKind.RESTAURANTS, listOf(DiscoveryResultKind.RESTAURANTS)))))
        override suspend fun getDiscoveryPage(categoryKey: String, kind: DiscoveryResultKind, cursor: String?): ApiResult<DiscoveryPage> {
            reads += "$categoryKey|${kind.name}|$cursor"
            if (categoryKey == "pizza") pizzaResult?.let { return it.await() }
            if (cursor != null && failCursor) return ApiResult.Error("Offline page")
            return ApiResult.Success(DiscoveryPage(12,
                dishes = if (kind == DiscoveryResultKind.DISHES) (if (cursor == null) (120L downTo 109L) else (108L downTo 97L)).map { dish(it, partial) } else emptyList(),
                restaurants = if (kind == DiscoveryResultKind.RESTAURANTS) (12L downTo 1L).map { DiscoveryRestaurant(restaurant(it), "UNKNOWN") } else emptyList(),
                partial = partial, warningCodes = if (partial) listOf("STORE_AVAILABILITY_UNKNOWN") else emptyList(),
                hasNext = cursor == null && kind == DiscoveryResultKind.DISHES,
                nextCursor = if (cursor == null && kind == DiscoveryResultKind.DISHES) "page2" else null))
        }
        override suspend fun getStores(channel: OrderChannel): ApiResult<List<Store>> = error("Global cannot read legacy stores")
        override suspend fun getChannelCategories(channel: OrderChannel): ApiResult<List<Category>> = error("Global cannot read menu sections")
        override suspend fun getStore(storeId: Long, channel: OrderChannel) = ApiResult.Success(restaurant(storeId))
        override suspend fun getCategories(storeId: Long, channel: OrderChannel) = ApiResult.Success(emptyList<Category>())
    }
    companion object {
        private fun category(key: String, default: DiscoveryResultKind = DiscoveryResultKind.DISHES, kinds: List<DiscoveryResultKind> = DiscoveryResultKind.entries) =
            DiscoveryCategory(key, key.replaceFirstChar(Char::uppercase), "en", if (key == "all") "ALL" else "DISH_FAMILY", default, kinds, "EXPLICIT_PRODUCT_CLASSIFICATION")
        private fun restaurant(id: Long) = Store(id, "R$id", "Restaurant $id", StoreType.RESTAURANT, "RESTAURANT", null, null, true, true, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 10, null, null, OrderChannel.FOOD)
        private fun dish(id: Long, unknown: Boolean): DiscoveryDish {
            val variant = ProductVariant(200 + id, id, "Regular", "", BigDecimal.ONE, UnitType.PORTION, "PORTION", BigDecimal("220.00"), 7, true, true, true, null, null, "INR")
            val product = Product(id, "Biryani $id", null, BigDecimal("180.00"), 7, null, null, true, storeId = 12, storeName = "Restaurant 12", orderChannel = OrderChannel.FOOD, variants = listOf(variant))
            return DiscoveryDish(product, BigDecimal("220.00"), "INR", "VARIANT", "Restaurant closed", if (unknown) "UNKNOWN" else "AVAILABLE", unknown, true, 3)
        }
    }
}
