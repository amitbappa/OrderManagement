package com.thinking.orderapplication.ui.store.list

import com.thinking.orderapplication.domain.model.Store

data class StoreListUiState(
    val isLoading: Boolean = true,
    val stores: List<Store> = emptyList(),
    val errorMessage: String? = null,
)
