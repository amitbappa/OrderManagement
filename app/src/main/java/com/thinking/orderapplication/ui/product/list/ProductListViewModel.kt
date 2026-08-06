package com.thinking.orderapplication.ui.product.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProductListViewModel @Inject constructor(
    private val productRepository: ProductRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProductListUiState())
    val uiState: StateFlow<ProductListUiState> = _uiState.asStateFlow()

    init {
        loadProducts()
    }

    fun loadProducts() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = productRepository.getProducts()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, products = result.data)
                }

                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        products = emptyList(),
                        errorMessage = result.message,
                    )
                }
            }
        }
    }
}
