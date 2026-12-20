package com.thinking.orderapplication.ui.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.DiscoveryResultKind
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.repository.StoreRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeDiscoveryState(
    val selectedCategory: String? = null,
    val categoryNames: List<String> = emptyList(),
    val restaurants: List<Store> = emptyList(),
    // A successful empty response is ready; a failed/missing response is not.
    val resultsReady: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val warningMessage: String? = null,
    val unsupportedCategory: Boolean = false,
    val removedCategory: String? = null,
    internal val global: GlobalDiscoveryState? = GlobalDiscoveryState(),
)

/** Home owns capability selection; legacy menu-section state stays isolated from global keys. */
@HiltViewModel
class HomeDiscoveryViewModel @Inject constructor(
    private val repository: StoreRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private var selectedCategory: String? = savedStateHandle[CATEGORY_KEY]
    // Older saved selections have no provenance flag: validate them after successful reads.
    private var selectedWasAvailable: Boolean = savedStateHandle[AVAILABLE_KEY] ?: (selectedCategory != null)
    private var removedCategory: String? = savedStateHandle[REMOVED_KEY]
    private var stores: List<Store>? = null
    private var categories: List<Category>? = null
    private var storeError: String? = null
    private var categoryError: String? = null
    private var requested = false
    private var loading = false
    private var storesNeedLoad = true
    private var categoriesNeedLoad = true
    private val _state = MutableStateFlow(HomeDiscoveryState(selectedCategory = selectedCategory, removedCategory = removedCategory))
    val state = _state.asStateFlow()

    private var legacy = false
    private var activeChannel = OrderChannel.FOOD
    private val global = GlobalHomeDiscovery(repository, savedStateHandle, viewModelScope,
        publish = { _state.value = HomeDiscoveryState(global = it) },
        disabled = { legacy = true; if (activeChannel == OrderChannel.FOOD) load() })

    fun ensureLoaded(channel: OrderChannel, combined: Boolean = false, ownerId: String? = null) {
        activeChannel = channel
        if (legacy) {
            if (channel == OrderChannel.FOOD && !requested) load()
        } else global.activate(channel, combined, ownerId)
    }
    fun selectGlobalCategory(key: String) = global.selectCategory(key)
    fun selectResultKind(kind: DiscoveryResultKind) = global.selectKind(kind)
    fun loadMore() = global.loadMore()
    fun loadMore(kind: DiscoveryResultKind) = global.loadMore(kind)
    fun retry(kind: DiscoveryResultKind) { if (!legacy) global.retry(kind) }

    fun selectCategory(name: String?) {
        val selection = name?.trim()?.takeIf(String::isNotEmpty)
        if (selectedCategory?.menuSectionKey() == selection?.menuSectionKey()) return
        selectedCategory = selection
        selectedWasAvailable = selection != null && _state.value.categoryNames.any {
            it.menuSectionKey() == selection.menuSectionKey()
        }
        removedCategory = null
        saveSelection()
        publish()
    }

    /** Retry only failed reads; successful channel data survives navigation and category taps. */
    fun retry() { if (legacy) load() else global.retry() }

    // Explicit refresh only; mode changes and recomposition still use ensureLoaded's cache.
    fun refresh() { if (legacy) load(refresh = true) else global.refresh() }

    private fun load(refresh: Boolean = false) {
        if (loading) return
        if (refresh) {
            storesNeedLoad = true
            categoriesNeedLoad = true
        }
        if (!storesNeedLoad && !categoriesNeedLoad) return
        requested = true
        loading = true
        storeError = null
        categoryError = null
        publish()
        viewModelScope.launch {
            val storeRequest = if (storesNeedLoad) async { repository.getStores(OrderChannel.FOOD) } else null
            val categoryRequest = if (categoriesNeedLoad) async { repository.getChannelCategories(OrderChannel.FOOD) } else null
            // Commit the pair together; category taps during a refresh still see the prior snapshot.
            val storeResult = storeRequest?.await()
            val categoryResult = categoryRequest?.await()
            when (val result = storeResult) {
                is ApiResult.Success -> {
                    stores = result.data.filter {
                        it.active && it.orderChannel == OrderChannel.FOOD && it.type == StoreType.RESTAURANT
                    }.distinctBy(Store::id) // Keep the server's ordering, including ties.
                    storesNeedLoad = false
                }
                is ApiResult.Error -> storeError = result.message
                null -> Unit
            }
            when (val result = categoryResult) {
                is ApiResult.Success -> {
                    categories = result.data.filter {
                        it.active && it.orderChannel == OrderChannel.FOOD && it.name.isNotBlank()
                    }.distinctBy(Category::id)
                    categoriesNeedLoad = false
                }
                is ApiResult.Error -> categoryError = result.message
                null -> Unit
            }
            loading = false
            publish()
        }
    }

    private fun publish() {
        val foodStores = stores.orEmpty()
        val storeIds = foodStores.mapTo(hashSetOf(), Store::id)
        val menuSections = categories.orEmpty().filter { it.storeId in storeIds }
        val categoryNames = menuSections.map { it.name.trim() }.distinctBy(String::menuSectionKey)
        val matchingName = selectedCategory?.let { selected ->
            categoryNames.firstOrNull { it.menuSectionKey() == selected.menuSectionKey() }
        }
        if (matchingName != null) {
            selectedCategory = matchingName
            selectedWasAvailable = true
            saveSelection()
        } else if (selectedCategory != null && selectedWasAvailable && !loading &&
            stores != null && categories != null && storeError == null && categoryError == null) {
            // Only authoritative success can remove a previously valid (or legacy saved) query.
            // Explicit unsupported labels remain unsupported rather than receiving unrelated results.
            removedCategory = selectedCategory
            selectedCategory = null
            selectedWasAvailable = false
            saveSelection()
        }
        val selectedSections = selectedCategory?.let { name ->
            menuSections.filter { it.name.menuSectionKey() == name.menuSectionKey() }
        }
        val matchingStoreIds = selectedSections?.mapTo(hashSetOf(), Category::storeId)
        val resultsReady = stores != null && (selectedCategory == null || categories != null)
        val failure = storeError ?: categoryError
        _state.value = HomeDiscoveryState(
            global = null,
            selectedCategory = selectedCategory,
            categoryNames = categoryNames,
            restaurants = if (matchingStoreIds == null) foodStores else foodStores.filter { it.id in matchingStoreIds },
            resultsReady = resultsReady,
            isLoading = loading && !resultsReady,
            isRefreshing = loading && resultsReady,
            errorMessage = failure.takeUnless { resultsReady },
            warningMessage = failure.takeIf { resultsReady },
            unsupportedCategory = selectedCategory != null && stores != null && categories != null && selectedSections.isNullOrEmpty(),
            removedCategory = removedCategory,
        )
    }

    private fun saveSelection() {
        savedStateHandle[CATEGORY_KEY] = selectedCategory
        savedStateHandle[AVAILABLE_KEY] = selectedWasAvailable
        savedStateHandle[REMOVED_KEY] = removedCategory
    }

    private companion object {
        const val CATEGORY_KEY = "homeFoodMenuSection"
        const val AVAILABLE_KEY = "homeFoodMenuSectionWasAvailable"
        const val REMOVED_KEY = "homeFoodRemovedMenuSection"
    }
}

// Exact menu labels only: no synonyms, translations, product-name matching or cuisine aliases.
internal fun String.menuSectionKey(): String = trim().lowercase(Locale.ROOT)
