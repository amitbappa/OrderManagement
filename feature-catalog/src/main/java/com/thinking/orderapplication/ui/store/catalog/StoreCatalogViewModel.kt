package com.thinking.orderapplication.ui.store.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductPage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StoreCatalogViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val storeRepository: StoreRepository,
    private val productRepository: ProductRepository,
    private val accountSession: AccountSession,
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
) : ViewModel() {
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val storeId: Long = checkNotNull(savedStateHandle[STORE_ID_KEY])
    private val _uiState = MutableStateFlow(StoreCatalogUiState())
    val uiState = _uiState.asStateFlow()
    private var request: Job? = null
    private var owner: SessionGeneration? = null

    init { loadCatalog() }

    fun loadCatalog() {
        if (request?.isActive == true) return
        _uiState.update { it.copy(isLoading = true, isLoadingMore = false, errorMessage = null) }
        request = viewModelScope.launch {
            val generation = accountSession.currentGeneration()
            if (generation == null) {
                _uiState.value = StoreCatalogUiState(isLoading = false, errorMessage = "Please log in to continue.")
                return@launch
            }
            if (owner != null && owner != generation) _uiState.value = StoreCatalogUiState()
            owner = generation
            val scope = "${generation.id}:${channel.name}:$storeId"
            val restore = channel == OrderChannel.MARKET && savedStateHandle.get<String>(SCOPE_KEY) == scope
            val savedCategory = if (restore) savedStateHandle.get<Long>(CATEGORY_KEY) else null
            val savedPage = if (restore) savedStateHandle.get<Int>(PAGE_KEY)?.coerceAtLeast(0) ?: 0 else 0
            val savedScroll = if (restore) CatalogScroll(
                savedStateHandle[ANCHOR_KEY], savedStateHandle.get<Int>(OFFSET_KEY)?.coerceAtLeast(0) ?: 0,
                readBottom(),
            ) else CatalogScroll()
            val disclosures = async { storeRepository.getDisclosures(storeId) }
            val store = async { storeRepository.getStore(storeId, channel) }
            val categories = async { storeRepository.getCategories(storeId, channel) }
            val storeResult = store.await()
            val categoryResult = categories.await()
            val error = listOf(storeResult, categoryResult).filterIsInstance<ApiResult.Error>().firstOrNull()
            if (error != null) {
                publish(generation) { showCatalogError(error) }
                return@launch
            }
            val storeData = (storeResult as ApiResult.Success).data
            val categoryData = (categoryResult as ApiResult.Success).data
            val validCategory = savedCategory?.takeIf { id ->
                categoryData.any { it.id == id && it.active && it.storeId == storeId }
            }
            var category = validCategory
            var sameCategory = category == savedCategory
            var result = readPages(category, if (sameCategory) savedPage else 0)
            // A category can disappear between the category and product reads.
            if (category != null && result is ApiResult.Error && result.isUnavailable()) {
                category = null
                sameCategory = false
                result = readPages(null, 0)
            }
            val disclosureData = disclosures.await()
            publish(generation) {
                if (result is ApiResult.Error) {
                    showCatalogError(result)
                    return@publish
                }
                val page = (result as ApiResult.Success).data
                val scroll = savedScroll.takeIf { sameCategory && it.isPresentIn(page) } ?: CatalogScroll()
                _uiState.value = StoreCatalogUiState(
                    isLoading = false,
                    store = storeData,
                    disclosures = disclosureData,
                    categories = if (channel == OrderChannel.MARKET) categoryData.filter {
                        it.active && it.storeId == storeId && (sameCategory || it.id != savedCategory)
                    } else categoryData,
                    selectedCategoryId = category,
                    products = page.products,
                    currentPage = page.pageNumber,
                    isLastPage = page.last,
                    scroll = scroll,
                )
                if (channel == OrderChannel.MARKET) {
                    savedStateHandle[SCOPE_KEY] = scope
                    savePosition()
                }
            }
        }
    }

    fun selectCategory(categoryId: Long?) {
        val state = _uiState.value
        val generation = owner ?: return
        if (state.selectedCategoryId == categoryId || state.isLoading) return
        if (categoryId != null && state.categories.none { it.id == categoryId && it.active }) return
        request?.cancel()
        _uiState.update {
            it.copy(selectedCategoryId = categoryId, isLoading = true, isLoadingMore = false,
                products = emptyList(), currentPage = 0, isLastPage = true, errorMessage = null, scroll = CatalogScroll())
        }
        savePosition()
        request = viewModelScope.launch {
            val result = readPages(categoryId, 0)
            publish(generation) {
                when (result) {
                    is ApiResult.Success -> {
                        val page = result.data
                        _uiState.update { it.copy(isLoading = false, products = page.products,
                            currentPage = page.pageNumber, isLastPage = page.last) }
                        savePosition()
                    }
                    is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        val generation = owner ?: return
        if (state.isLoading || state.isLoadingMore || state.isLastPage || request?.isActive == true) return
        _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }
        request = viewModelScope.launch {
            val next = state.currentPage + 1
            val result = readPage(state.selectedCategoryId, next)
            publish(generation) {
                when (result) {
                    is ApiResult.Success -> {
                        val page = result.data
                        _uiState.update {
                            it.copy(
                                isLoadingMore = false, products = (it.products + page.products).distinctBy { product -> product.id },
                                currentPage = page.pageNumber, isLastPage = page.last,
                            )
                        }
                        savePosition()
                    }
                    is ApiResult.Error -> _uiState.update { it.copy(isLoadingMore = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun rememberScroll(categoryId: Long?, scroll: CatalogScroll) {
        val state = _uiState.value
        if (channel != OrderChannel.MARKET || state.isLoading || state.selectedCategoryId != categoryId) return
        if (scroll.key == "loading" || scroll.key == "error") return
        if (state.scroll == scroll) return
        _uiState.update { it.copy(scroll = scroll) }
        savePosition()
    }

    private suspend fun readPages(category: Long?, through: Int): ApiResult<ProductPage> {
        val products = mutableListOf<Product>()
        var number = 0
        while (true) {
            when (val result = readPage(category, number)) {
                is ApiResult.Error -> return result
                is ApiResult.Success -> {
                    val page = result.data
                    products += page.products
                    if (page.last || number >= through) {
                        return ApiResult.Success(page.copy(products = products.distinctBy { it.id }))
                    }
                    number++
                }
            }
        }
    }

    private suspend fun readPage(category: Long?, number: Int): ApiResult<ProductPage> {
        val result = productRepository.getStoreProducts(storeId, channel, category, number)
        currentCoroutineContext().ensureActive()
        if (result is ApiResult.Success && result.data.pageNumber != number) {
            return ApiResult.Error("The catalog page changed. Please try again.")
        }
        return result
    }

    private suspend fun publish(generation: SessionGeneration, update: () -> Unit) {
        currentCoroutineContext().ensureActive()
        accountSession.publishIfCurrent(generation, update)
    }

    private fun showCatalogError(error: ApiResult.Error) {
        if (error.isUnavailable()) {
            _uiState.value = StoreCatalogUiState(
                isLoading = false, errorMessage = "This store is no longer available for browsing.",
            )
        } else {
            _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
        }
    }

    private fun ApiResult.Error.isUnavailable() = statusCode == 404 || statusCode == 410

    private fun readBottom(): CatalogBottom? {
        val lastKey = savedStateHandle.get<String>(BOTTOM_KEY) ?: return null
        val width = savedStateHandle.get<Int>(BOTTOM_WIDTH_KEY)?.takeIf { it > 0 } ?: return null
        val height = savedStateHandle.get<Int>(BOTTOM_HEIGHT_KEY)?.takeIf { it > 0 } ?: return null
        val scale = savedStateHandle.get<Float>(BOTTOM_SCALE_KEY)?.takeIf { it > 0 } ?: return null
        return CatalogBottom(lastKey, width, height, scale)
    }

    private fun savePosition() {
        if (channel != OrderChannel.MARKET || savedStateHandle.get<String>(SCOPE_KEY) == null) return
        val state = _uiState.value
        savedStateHandle[CATEGORY_KEY] = state.selectedCategoryId
        savedStateHandle[PAGE_KEY] = state.currentPage
        savedStateHandle[ANCHOR_KEY] = state.scroll.key
        savedStateHandle[OFFSET_KEY] = state.scroll.offset
        val bottom = state.scroll.bottom
        savedStateHandle[BOTTOM_KEY] = bottom?.lastKey
        savedStateHandle[BOTTOM_WIDTH_KEY] = bottom?.width
        savedStateHandle[BOTTOM_HEIGHT_KEY] = bottom?.height
        savedStateHandle[BOTTOM_SCALE_KEY] = bottom?.fontScale
    }

    companion object {
        const val STORE_ID_KEY = "storeId"
        private const val SCOPE_KEY = "catalogScope"
        private const val CATEGORY_KEY = "catalogCategory"
        private const val PAGE_KEY = "catalogPage"
        private const val ANCHOR_KEY = "catalogAnchor"
        private const val OFFSET_KEY = "catalogOffset"
        private const val BOTTOM_KEY = "catalogBottomKey"
        private const val BOTTOM_WIDTH_KEY = "catalogBottomWidth"
        private const val BOTTOM_HEIGHT_KEY = "catalogBottomHeight"
        private const val BOTTOM_SCALE_KEY = "catalogBottomFontScale"
    }
}
