package com.thinking.orderapplication.ui.address

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.domain.repository.AddressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddressListViewModel @Inject constructor(
    private val repository: AddressRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AddressListUiState())
    val uiState: StateFlow<AddressListUiState> = _uiState.asStateFlow()
    private var loadingAddresses = false
    private var addressLoadFailed = false

    init {
        viewModelScope.launch {
            repository.addresses.collect { list ->
                _uiState.update { state ->
                    state.copy(
                        addresses = list,
                        pendingDelete = state.pendingDelete?.takeIf { pending ->
                            list.any { it.id == pending.id }
                        },
                    )
                }
            }
        }
        loadAddresses()
    }

    fun loadAddresses(refresh: Boolean = false) {
        if (loadingAddresses) return
        loadingAddresses = true
        _uiState.update { it.copy(isLoading = !refresh, isRefreshing = refresh, errorMessage = null) }
        viewModelScope.launch {
            try {
                when (val result = repository.getAddresses()) {
                    is ApiResult.Success -> {
                        addressLoadFailed = false
                        _uiState.update { it.copy(isLoading = false, isRefreshing = false) }
                    }
                    is ApiResult.Error -> {
                        addressLoadFailed = true
                        _uiState.update { it.copy(isLoading = false, isRefreshing = false, errorMessage = result.message) }
                    }
                }
            } finally {
                loadingAddresses = false
            }
        }
    }

    /** Home Retry recovers a failed read without refetching an already healthy address list. */
    fun retryFailedLoad() {
        if (addressLoadFailed) loadAddresses()
    }

    fun requestDelete(address: Address) { if (_uiState.value.deletingAddressId == null) _uiState.update { it.copy(pendingDelete = address) } }
    fun dismissDelete() { if (_uiState.value.deletingAddressId == null) _uiState.update { it.copy(pendingDelete = null) } }
    fun confirmDelete() {
        val address = _uiState.value.pendingDelete ?: return
        if (_uiState.value.deletingAddressId != null) return
        _uiState.update { it.copy(deletingAddressId = address.id, errorMessage = null) }
        viewModelScope.launch {
            when (val result = repository.deleteAddress(address.id)) {
                is ApiResult.Success -> _uiState.update { it.copy(deletingAddressId = null, pendingDelete = null) }
                is ApiResult.Error -> _uiState.update { it.copy(deletingAddressId = null, pendingDelete = null, errorMessage = result.message) }
            }
        }
    }

    fun setDefault(addressId: Long) {
        if (_uiState.value.settingDefaultId != null) return
        _uiState.update { it.copy(settingDefaultId = addressId, errorMessage = null) }
        viewModelScope.launch {
            when (val result = repository.setDefault(addressId)) {
                is ApiResult.Success -> _uiState.update { it.copy(settingDefaultId = null) }
                is ApiResult.Error -> _uiState.update { it.copy(settingDefaultId = null, errorMessage = result.message) }
            }
        }
    }
}
