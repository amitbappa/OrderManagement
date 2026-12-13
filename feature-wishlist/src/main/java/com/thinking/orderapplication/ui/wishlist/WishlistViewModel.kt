package com.thinking.orderapplication.ui.wishlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.repository.WishlistRepository
import com.thinking.orderapplication.domain.model.WishlistItem
import com.thinking.orderapplication.domain.common.ApiErrorKind
import com.thinking.orderapplication.domain.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

@HiltViewModel
class WishlistViewModel @Inject constructor(
    private val repository: WishlistRepository,
    private val cartRepository: CartRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
) : ViewModel() {
    private val unified = savedStateHandle[UNIFIED_ARGUMENT] ?: false
    private val channel = if (unified) null else channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val initialFilter = if (unified) {
        savedStateHandle.get<String>(FILTER_KEY)?.let { runCatching { WishlistFilter.valueOf(it) }.getOrNull() } ?: WishlistFilter.ALL
    } else if (channel == com.thinking.orderapplication.config.OrderChannel.FOOD) WishlistFilter.FOOD else WishlistFilter.MARKET
    private val _uiState = MutableStateFlow(WishlistUiState(filter = initialFilter, showFilters = unified))
    val uiState: StateFlow<WishlistUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        if (!unified) viewModelScope.launch {
            repository.wishlist(requireNotNull(channel)).collect { wishlist ->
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
        loadJob = viewModelScope.launch {
            val requestedFilter = _uiState.value.filter
            when (val result = load(requestedFilter)) {
                is ApiResult.Success -> _uiState.update {
                    if (it.filter != requestedFilter) return@update it
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        wishlist = result.data,
                        loadErrorMessage = null,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    if (it.filter != requestedFilter) return@update it
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        loadErrorMessage = result.message,
                    )
                }
            }
        }
    }

    fun selectFilter(filter: WishlistFilter) {
        if (!unified || filter == _uiState.value.filter) return
        savedStateHandle[FILTER_KEY] = filter.name
        loadJob?.cancel()
        _uiState.value = WishlistUiState(filter = filter, showFilters = true)
        loadWishlist()
    }

    private suspend fun load(filter: WishlistFilter): ApiResult<com.thinking.orderapplication.domain.model.Wishlist> =
        filter.channel?.let { repository.getWishlist(it) } ?: coroutineScope {
            val food = async { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.FOOD) }
            val market = async { repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) }
            combineWishlist(food.await(), market.await())
        }

    fun removeProduct(item: WishlistItem) {
        val state = _uiState.value
        if (state.removingItem != null) return
        val productId = item.productId
        _uiState.update {
            it.copy(
                removingItem = item.orderChannel to productId,
                errorMessage = null,
                successMessage = null,
            )
        }
        viewModelScope.launch {
            val itemChannel = item.orderChannel
            if (itemChannel != com.thinking.orderapplication.config.OrderChannel.FOOD && itemChannel != com.thinking.orderapplication.config.OrderChannel.MARKET) {
                _uiState.update { it.copy(removingItem = null, errorMessage = "Unable to determine item channel.") }
                return@launch
            }
            when (val result = repository.removeProduct(itemChannel, productId)) {
                is ApiResult.Success -> _uiState.update {
                    if (it.filter.channel?.let { channel -> channel != itemChannel } == true) return@update it
                    it.copy(
                        removingItem = null,
                        wishlist = if (it.filter == WishlistFilter.ALL) it.wishlist?.let { wishlist ->
                            val items = wishlist.items.filterNot { item -> item.productId == productId && item.orderChannel == itemChannel }
                            wishlist.copy(items = items, totalItems = items.size)
                        } else result.data,
                        successMessage = "Removed from wishlist.",
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    if (it.filter.channel?.let { channel -> channel != itemChannel } == true) return@update it
                    it.copy(removingItem = null, errorMessage = result.message)
                }
            }
        }
    }

    fun addToCart(item: WishlistItem) {
        val state = _uiState.value
        if (state.addingToCartItem != null) return
        if (!item.active || !item.available || !item.inStock) return
        _uiState.update {
            it.copy(
                addingToCartItem = item.orderChannel to item.productId,
                errorMessage = null,
                successMessage = null,
            )
        }
        viewModelScope.launch {
            val itemChannel = item.orderChannel
            if (itemChannel != com.thinking.orderapplication.config.OrderChannel.FOOD && itemChannel != com.thinking.orderapplication.config.OrderChannel.MARKET) {
                _uiState.update { it.copy(addingToCartItem = null, errorMessage = "Unable to determine item channel.") }
                return@launch
            }
            when (val result = cartRepository.addToCart(
                itemChannel,
                item.productId,
                INITIAL_QUANTITY,
                item.selectedVariantId,
            )) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        addingToCartItem = null,
                        successMessage = "Added to cart.",
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(addingToCartItem = null, errorMessage = result.message)
                }
            }
        }
    }

    companion object {
        const val INITIAL_QUANTITY = 1
        const val UNIFIED_ARGUMENT = "unifiedAccountExperience"
        private const val FILTER_KEY = "wishlistFilter"
    }
}

internal fun combineWishlist(
    food: ApiResult<com.thinking.orderapplication.domain.model.Wishlist>,
    market: ApiResult<com.thinking.orderapplication.domain.model.Wishlist>,
): ApiResult<com.thinking.orderapplication.domain.model.Wishlist> {
    val errors = listOfNotNull(food as? ApiResult.Error, market as? ApiResult.Error)
    errors.firstOrNull { it.kind == ApiErrorKind.AUTHENTICATION_REQUIRED }?.let { return it }
    errors.firstOrNull { it.kind != ApiErrorKind.FEATURE_UNAVAILABLE }?.let { return it }
    errors.firstOrNull()?.let { return it }
    food as ApiResult.Success
    market as ApiResult.Success
    val items = (food.data.items + market.data.items)
        .distinctBy { it.orderChannel to it.productId }
        .sortedWith(compareByDescending<WishlistItem> { it.addedAt }.thenBy { it.orderChannel.name }.thenBy { it.id })
    return ApiResult.Success(com.thinking.orderapplication.domain.model.Wishlist(0, food.data.userId, items, items.size))
}
