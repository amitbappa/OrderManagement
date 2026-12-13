package com.thinking.orderapplication.ui.wishlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.WishlistRepository
import com.thinking.orderapplication.domain.common.ApiErrorKind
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
    private val wishlist = repository.wishlist(channel)
    private val _uiState = MutableStateFlow(wishlist.value.let { current ->
        ProductWishlistUiState(
            isLoading = current == null,
            isWishlisted = current?.contains(productId) == true,
        )
    })
    val uiState: StateFlow<ProductWishlistUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            wishlist.collect { current ->
                _uiState.update { it.copy(isWishlisted = current?.contains(productId) == true) }
            }
        }
        if (_uiState.value.isLoading) {
            refresh()
        }
    }

    fun refresh() {
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            when (val result = repository.getWishlist(channel)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isWishlisted = result.data.contains(productId),
                        errorMessage = null,
                        isUnavailable = false,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = result.message,
                        isUnavailable = result.kind == ApiErrorKind.FEATURE_UNAVAILABLE,
                    )
                }
            }
        }
    }

    fun toggle(selectedVariantId: Long?) {
        val state = _uiState.value
        if (state.isUpdating || state.isLoading || state.isUnavailable) return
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
                    it.copy(
                        isUpdating = false,
                        errorMessage = result.message,
                        isUnavailable = result.kind == ApiErrorKind.FEATURE_UNAVAILABLE,
                    )
                }
            }
        }
    }

    companion object {
        const val PRODUCT_ID_KEY = "productId"
    }
}
