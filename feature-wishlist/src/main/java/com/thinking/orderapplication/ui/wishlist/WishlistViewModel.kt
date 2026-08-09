package com.thinking.orderapplication.ui.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.repository.WishlistRepository
import com.thinking.orderapplication.domain.model.WishlistItem
import com.thinking.orderapplication.domain.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WishlistViewModel @Inject constructor(
    private val repository: WishlistRepository,
    private val cartRepository: CartRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WishlistUiState())
    val uiState: StateFlow<WishlistUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.wishlist.collect { wishlist ->
                _uiState.update { it.copy(wishlist = wishlist) }
            }
        }
        loadWishlist()
    }

    fun loadWishlist(refresh: Boolean = false) {
        val state = _uiState.value
        if (state.isRefreshing || (state.isLoading && state.wishlist != null)) return
        _uiState.update {
            it.copy(
                isLoading = !refresh,
                isRefreshing = refresh,
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            when (val result = repository.getWishlist()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        wishlist = result.data,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    fun removeProduct(productId: Long) {
        val state = _uiState.value
        if (state.removingProductId != null) return
        _uiState.update {
            it.copy(
                removingProductId = productId,
                errorMessage = null,
                successMessage = null,
            )
        }
        viewModelScope.launch {
            when (val result = repository.removeProduct(productId)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        removingProductId = null,
                        wishlist = result.data,
                        successMessage = "Removed from wishlist.",
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(removingProductId = null, errorMessage = result.message)
                }
            }
        }
    }

    fun addToCart(item: WishlistItem) {
        val state = _uiState.value
        if (state.addingToCartProductId != null) return
        if (!item.active || !item.available || !item.inStock) return
        _uiState.update {
            it.copy(
                addingToCartProductId = item.productId,
                errorMessage = null,
                successMessage = null,
            )
        }
        viewModelScope.launch {
            when (val result = cartRepository.addToCart(
                item.productId,
                INITIAL_QUANTITY,
                item.selectedVariantId,
            )) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        addingToCartProductId = null,
                        successMessage = "Added to cart.",
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(addingToCartProductId = null, errorMessage = result.message)
                }
            }
        }
    }

    private companion object {
        const val INITIAL_QUANTITY = 1
    }
}
