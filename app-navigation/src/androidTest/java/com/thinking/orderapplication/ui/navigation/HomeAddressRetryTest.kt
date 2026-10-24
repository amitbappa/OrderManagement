package com.thinking.orderapplication.ui.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.repository.AddressRepository
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.ui.address.AddressListViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Actual Home and ViewModels with isolated repositories; never logs in or contacts the QA backend. */
class HomeAddressRetryTest {
    @get:Rule val rule = createComposeRule()

    @Test fun globalHomeRetryRecoversAddressAndKeepsFoodMarketSelection() = recovery(global = true)

    @Test fun disabledDiscoveryLegacyRetryAlsoRecoversAddress() = recovery(global = false)

    private fun recovery(global: Boolean) {
        val catalog = Catalog(global)
        val addresses = Addresses()
        showHome(catalog, addresses)
        rule.onNodeWithText("Choose delivery address").assertExists()
        rule.onNodeWithText("Offline catalog").assertExists()
        rule.runOnIdle { assertEquals(1, addresses.reads); catalog.online = true }

        rule.onNodeWithText("Retry").performClick()
        rule.onNodeWithText("Loading delivery address…").assertExists()
        rule.runOnIdle {
            assertEquals(2, addresses.reads)
            addresses.recovery.complete(ApiResult.Success(listOf(OTHER, DEFAULT)))
        }
        rule.onNodeWithText(DEFAULT.addressLine1).assertExists()
        rule.onNodeWithText("Choose delivery address").assertDoesNotExist()
        rule.onNodeWithText("Loading delivery address…").assertDoesNotExist()
        if (global) rule.onNodeWithTag("global-category-biryani").assertIsSelected()

        rule.onNodeWithContentDescription("Market mode").performClick().assertIsSelected()
        rule.onNodeWithText(DEFAULT.addressLine1).assertExists()
        rule.onNodeWithTag("home-result-kinds").assertDoesNotExist()
        rule.onNodeWithContentDescription("Food mode").performClick().assertIsSelected()
        rule.onNodeWithText(DEFAULT.addressLine1).assertExists()
        if (global) rule.onNodeWithTag("global-category-biryani").assertIsSelected()
        rule.runOnIdle {
            assertEquals(2, addresses.reads)
            assertEquals(DEFAULT, addresses.addresses.value.single { it.isDefault })
            assertEquals(0, addresses.mutations)
        }
    }

    @Test fun repeatedCatalogRetryDoesNotReloadAHealthyDefaultAddress() {
        val catalog = Catalog(global = true)
        val addresses = Addresses(initiallyHealthy = true)
        showHome(catalog, addresses)
        rule.onNodeWithText(DEFAULT.addressLine1).assertExists()

        repeat(2) {
            rule.onNodeWithText("Retry").performClick()
            rule.onNodeWithText("Offline catalog").assertExists()
            rule.onNodeWithText(DEFAULT.addressLine1).assertExists()
        }
        rule.runOnIdle {
            assertEquals(1, addresses.reads)
            assertEquals(DEFAULT, addresses.addresses.value.single { it.isDefault })
            assertEquals(0, addresses.mutations)
            assertTrue(catalog.metadataReads >= 3)
        }
    }

    private fun showHome(catalog: Catalog, addresses: Addresses) {
        lateinit var home: HomeDiscoveryViewModel
        lateinit var address: AddressListViewModel
        rule.runOnIdle {
            home = HomeDiscoveryViewModel(catalog, SavedStateHandle(mapOf("globalFoodCategory" to "biryani")))
            address = AddressListViewModel(addresses)
        }
        rule.setContent {
            val state by address.uiState.collectAsStateWithLifecycle()
            // Bind the shared address state to the real header, with the same default-first policy.
            val label = state.addresses.firstOrNull { it.isDefault }?.addressLine1
                ?: state.addresses.firstOrNull()?.addressLine1
                ?: if (state.isLoading) "Loading delivery address…" else "Choose delivery address"
            MaterialTheme {
                CustomerHomeDiscoveryRoute(
                    deliveryAddress = label, onDeliveryAddress = {}, onBrowse = {}, onSearch = {},
                    cartItemCount = 0, onCart = {}, imageBaseUrl = "https://example.invalid/",
                    onStore = {}, viewModel = home, onRetryAddress = address::retryFailedLoad,
                )
            }
        }
    }

    private class Addresses(private val initiallyHealthy: Boolean = false) : AddressRepository {
        override val addresses = MutableStateFlow<List<Address>>(emptyList())
        val recovery = CompletableDeferred<ApiResult<List<Address>>>()
        var reads = 0
        var mutations = 0
        override suspend fun getAddresses(): ApiResult<List<Address>> {
            reads++
            val result = if (reads == 1) {
                if (initiallyHealthy) ApiResult.Success(listOf(OTHER, DEFAULT)) else ApiResult.Error("Offline address")
            } else recovery.await()
            if (result is ApiResult.Success) addresses.value = result.data
            return result
        }
        override suspend fun getAddress(addressId: Long) = error("Home must not load an individual address")
        override suspend fun createAddress(request: AddressInput): ApiResult<Address> { mutations++; error("Unexpected write") }
        override suspend fun updateAddress(addressId: Long, request: AddressInput): ApiResult<Address> { mutations++; error("Unexpected write") }
        override suspend fun deleteAddress(addressId: Long): ApiResult<Unit> { mutations++; error("Unexpected write") }
        override suspend fun setDefault(addressId: Long): ApiResult<Address> { mutations++; error("Unexpected write") }
    }

    private class Catalog(private val global: Boolean) : StoreRepository {
        var online = false
        var metadataReads = 0
        override suspend fun getDiscoveryMetadata(locale: String): ApiResult<DiscoveryMetadata> {
            metadataReads++
            if (!global) return ApiResult.Error("Disabled", 404, "DISCOVERY_NOT_ENABLED")
            if (!online) return ApiResult.Error("Offline catalog")
            return ApiResult.Success(DiscoveryMetadata(4, listOf(DiscoveryCategory(
                "biryani", "Biryani", "en", "DISH_FAMILY", DiscoveryResultKind.DISHES,
                listOf(DiscoveryResultKind.DISHES, DiscoveryResultKind.RESTAURANTS), "EXPLICIT_PRODUCT_CLASSIFICATION",
            ))))
        }
        override suspend fun getDiscoveryPage(categoryKey: String, kind: DiscoveryResultKind, cursor: String?) =
            ApiResult.Success(DiscoveryPage(4, partial = false, warningCodes = emptyList(), hasNext = false, nextCursor = null))
        override suspend fun getStores(channel: OrderChannel): ApiResult<List<Store>> =
            if (online) ApiResult.Success(emptyList()) else ApiResult.Error("Offline catalog")
        override suspend fun getChannelCategories(channel: OrderChannel): ApiResult<List<Category>> =
            if (online) ApiResult.Success(emptyList()) else ApiResult.Error("Offline catalog")
        override suspend fun getStore(storeId: Long, channel: OrderChannel) = error("unused")
        override suspend fun getCategories(storeId: Long, channel: OrderChannel) = ApiResult.Success(emptyList<Category>())
    }

    companion object {
        private val DEFAULT = Address(2, "QA customer", "0000000000", "Recovered default street", null,
            "QA City", "QA State", "000000", "India", "HOME", true, null, null, latitude = 12.0, longitude = 77.0)
        private val OTHER = DEFAULT.copy(id = 1, addressLine1 = "Other street", isDefault = false)
    }
}
