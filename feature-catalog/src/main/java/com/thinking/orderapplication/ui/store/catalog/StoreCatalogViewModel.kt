package com.thinking.orderapplication.ui.store.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.domain.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StoreCatalogViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val storeRepository: StoreRepository,
    private val productRepository: ProductRepository,
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
) : ViewModel() {
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val storeId: Long = checkNotNull(savedStateHandle[STORE_ID_KEY])
    private val _uiState = MutableStateFlow(StoreCatalogUiState())
    val uiState = _uiState.asStateFlow()

    init { loadCatalog() }

    fun loadCatalog() = viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        val disclosures = async { storeRepository.getDisclosures(storeId) }
        val store = async { storeRepository.getStore(storeId, channel) }
        val categories = async { storeRepository.getCategories(storeId, channel) }
        val products = async { productRepository.getStoreProducts(storeId, channel) }
        val storeResult = store.await()
        val categoryResult = categories.await()
        val productResult = products.await()
        val error = when {
            storeResult is ApiResult.Error -> storeResult
            categoryResult is ApiResult.Error -> categoryResult
            productResult is ApiResult.Error -> productResult
            else -> null
        }
        if (error != null) {
            if (error.statusCode == 404 || error.statusCode == 410) {
                _uiState.value = StoreCatalogUiState(
                    isLoading = false,
                    errorMessage = "This store is no longer available for browsing.",
                )
            } else {
                _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
            }
            return@launch
        }
        val storeData = (storeResult as ApiResult.Success).data
        val categoryData = (categoryResult as ApiResult.Success).data
        val page = (productResult as ApiResult.Success).data
        _uiState.value = StoreCatalogUiState(
            isLoading = false,
            store = storeData,
            disclosures = disclosures.await(),
            categories = categoryData,
            products = page.products,
            currentPage = page.pageNumber,
            isLastPage = page.last,
        )
    }

    fun selectCategory(categoryId: Long?) {
        if (_uiState.value.selectedCategoryId == categoryId || _uiState.value.isLoading) return
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
        loadProducts(categoryId)
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || state.isLastPage) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            when (val result = productRepository.getStoreProducts(
                storeId, channel, state.selectedCategoryId, state.currentPage + 1,
            )) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        products = it.products + result.data.products,
                        currentPage = result.data.pageNumber,
                        isLastPage = result.data.last,
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoadingMore = false, errorMessage = result.message) }
            }
        }
    }

    private fun loadProducts(categoryId: Long?) = viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true, products = emptyList(), errorMessage = null) }
        when (val result = productRepository.getStoreProducts(storeId, channel, categoryId)) {
            is ApiResult.Success -> _uiState.update {
                it.copy(
                    isLoading = false,
                    products = result.data.products,
                    currentPage = result.data.pageNumber,
                    isLastPage = result.data.last,
                )
            }
            is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
        }
    }

    companion object { const val STORE_ID_KEY = "storeId" }
}
