package com.thinking.orderapplication.ui.product.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProductDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productRepository: ProductRepository,
    private val cartRepository: CartRepository,
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
) : ViewModel() {
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val productId: Long = checkNotNull(savedStateHandle[PRODUCT_ID_KEY])
    private val initialVariantId: Long? = savedStateHandle.get<Long>(INITIAL_VARIANT_ID_KEY)
        ?.takeIf { it > 0L }
    private val _uiState = MutableStateFlow(ProductDetailsUiState())
    val uiState: StateFlow<ProductDetailsUiState> = _uiState.asStateFlow()

    private var disclosureJob: Job? = null

    init {
        loadProduct()
    }

    fun loadProduct() {
        disclosureJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, disclosures = ProductDisclosureState.Loading) }
            when (val result = productRepository.getProduct(productId, channel)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            product = result.data,
                            selectedVariantId = result.data.selectableVariants
                                .firstOrNull { variant -> variant.id == initialVariantId }
                                ?.id ?: result.data.initialVariant()?.id,
                            quantity = 1,
                            disclosures = ProductDisclosureState.Loading,
                        )
                    }
                    loadDisclosures()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        product = null,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    fun retryDisclosures() {
        if (_uiState.value.disclosures == ProductDisclosureState.Failed) loadDisclosures()
    }

    private fun loadDisclosures() {
        val state = _uiState.value
        val product = state.product ?: return
        val variantId = state.selectedVariantId ?: product.defaultVariantId
        disclosureJob?.cancel()
        _uiState.update { it.copy(disclosures = ProductDisclosureState.Loading) }
        disclosureJob = viewModelScope.launch {
            val result = productRepository.verifiedDisclosures(productId, variantId)
            ensureActive()
            val disclosures = when (result) {
                is ApiResult.Error -> ProductDisclosureState.Failed
                is ApiResult.Success -> when {
                    result.data.any { (key, value) -> key.isNotBlank() && value.isNotBlank() } ->
                        ProductDisclosureState.Verified(result.data)
                    // An empty successful response is the legacy unscoped case only when
                    // the catalog supplies no variant and no default variant identity.
                    result.data.isEmpty() && variantId == null && product.variants.isEmpty() ->
                        ProductDisclosureState.NotApplicable
                    else -> ProductDisclosureState.Missing
                }
            }
            _uiState.update { it.copy(disclosures = disclosures) }
        }
    }

    fun increaseQuantity() {
        val state = _uiState.value
        val stock = selectedStock(state) ?: return
        if (!state.isAddingToCart && state.quantity < stock) {
            _uiState.update {
                it.copy(
                    quantity = it.quantity + 1,
                    addToCartMessage = null,
                    addToCartError = null,
                )
            }
        }
    }

    fun decreaseQuantity() {
        if (!_uiState.value.isAddingToCart && _uiState.value.quantity > 1) {
            _uiState.update {
                it.copy(
                    quantity = it.quantity - 1,
                    addToCartMessage = null,
                    addToCartError = null,
                )
            }
        }
    }

    fun addToCart() {
        val state = _uiState.value
        val product = state.product ?: return
        if (state.isLoading || state.isAddingToCart || state.quantity < 1 || !state.disclosures.permitsPurchase) return
        if (product.variants.isNotEmpty()) {
            val selected = product.variants.firstOrNull { it.id == state.selectedVariantId }
            if (selected?.canOrder != true) {
                _uiState.update {
                    it.copy(
                        addToCartMessage = null,
                        addToCartError = "This variant is unavailable.",
                    )
                }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAddingToCart = true,
                    addToCartMessage = null,
                    addToCartError = null,
                )
            }
            when (val result = cartRepository.addToCart(channel, product.id, state.quantity, state.selectedVariantId)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isAddingToCart = false,
                        addToCartMessage = "Added to cart.",
                        showCartForConflict = false,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isAddingToCart = false,
                        addToCartError = result.message,
                        showCartForConflict = result.statusCode == 409,
                    )
                }
            }
        }
    }

    fun selectVariant(variantId: Long) {
        val product = _uiState.value.product ?: return
        val variant = product.selectableVariants.firstOrNull { it.id == variantId } ?: return
        if (_uiState.value.isLoading || _uiState.value.isAddingToCart || _uiState.value.selectedVariantId == variantId) return
        _uiState.update {
            it.copy(
                selectedVariantId = variant.id,
                disclosures = ProductDisclosureState.Loading,
                quantity = it.quantity.coerceAtMost(variant.stock.coerceAtLeast(1)),
                addToCartMessage = null,
                addToCartError = null,
                showCartForConflict = false,
            )
        }
        loadDisclosures()
    }

    private fun selectedStock(state: ProductDetailsUiState): Int? {
        val product = state.product ?: return null
        return product.variants.firstOrNull { it.id == state.selectedVariantId }?.stock ?: product.stock
    }

    companion object {
        const val PRODUCT_ID_KEY = "productId"
        const val INITIAL_VARIANT_ID_KEY = "initialVariantId"
    }
}
