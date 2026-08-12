package com.thinking.orderapplication.ui.store.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.LegacyMarketScreenOrderChannelResolver
import com.thinking.orderapplication.domain.channel.ORDER_CHANNEL_ROUTE_ARGUMENT
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.domain.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StoreListViewModel @Inject constructor(
    private val repository: StoreRepository,
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
    channelResolver: ScreenOrderChannelResolver = LegacyMarketScreenOrderChannelResolver,
) : ViewModel() {
    private val channel = channelResolver.resolve(savedStateHandle[ORDER_CHANNEL_ROUTE_ARGUMENT])
    private val _uiState = MutableStateFlow(StoreListUiState())
    val uiState = _uiState.asStateFlow()

    init { loadStores() }

    fun loadStores() {
        if (_uiState.value.isLoading && _uiState.value.stores.isNotEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = repository.getStores(channel)) {
                is ApiResult.Success -> _uiState.value = StoreListUiState(
                    isLoading = false,
                    stores = result.data,
                )
                is ApiResult.Error -> _uiState.value = StoreListUiState(
                    isLoading = false,
                    errorMessage = result.message,
                )
            }
        }
    }
}
