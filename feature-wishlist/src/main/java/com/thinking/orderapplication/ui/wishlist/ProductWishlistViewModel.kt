package com.thinking.orderapplication.ui.wishlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.WishlistRepository
import com.thinking.orderapplication.domain.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProductWishlistViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WishlistRepository,
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
) : ViewModel() {
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val productId: Long =
        checkNotNull(savedStateHandle[PRODUCT_ID_KEY])
    private val _uiState = MutableStateFlow(ProductWishlistUiState())
    val uiState: StateFlow<ProductWishlistUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.wishlist(channel).collect { wishlist ->
                _uiState.update {
                    it.copy(
                        isLoading = wishlist == null,
                        isWishlisted = wishlist?.contains(productId) == true,
                    )
                }
            }
        }
        if (repository.wishlist(channel).value == null) {
            refresh()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            when (val result = repository.getWishlist(channel)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isWishlisted = result.data.contains(productId),
                        errorMessage = null,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun toggle(selectedVariantId: Long?) {
        val state = _uiState.value
        if (state.isUpdating || state.isLoading) return
        _uiState.update {
            it.copy(isUpdating = true, errorMessage = null, message = null)
        }
        viewModelScope.launch {
            val result = if (state.isWishlisted) {
                repository.removeProduct(channel, productId)
            } else {
                repository.addProduct(channel, productId, selectedVariantId)
            }
            when (result) {
                is ApiResult.Success -> _uiState.update {
                    val nowWishlisted = result.data.contains(productId)
                    it.copy(
                        isUpdating = false,
                        isWishlisted = nowWishlisted,
                        message = if (nowWishlisted) {
                            "Added to wishlist."
                        } else {
                            "Removed from wishlist."
                        },
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isUpdating = false, errorMessage = result.message)
                }
            }
        }
    }

    companion object {
        const val PRODUCT_ID_KEY = "productId"
    }
}
