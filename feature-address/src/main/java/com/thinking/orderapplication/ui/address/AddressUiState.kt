package com.thinking.orderapplication.ui.address

import com.thinking.orderapplication.domain.model.Address

data class AddressListUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val addresses: List<Address> = emptyList(),
    val errorMessage: String? = null,
    val deletingAddressId: Long? = null,
    val pendingDelete: Address? = null,
    val settingDefaultId: Long? = null,
)

data class AddressEditorUiState(
    val isLoading: Boolean = false,
    val addressId: Long? = null,
    val fullName: String = "",
    val phone: String = "",
    val addressLine1: String = "",
    val addressLine2: String = "",
    val city: String = "",
    val state: String = "",
    val postalCode: String = "",
    val country: String = "",
    val type: String = "HOME",
    val defaultAddress: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val coordinatesPersisted: Boolean = false,
    val coordinateSaveUnconfirmed: Boolean = false,
    val locationMessage: String? = null,
    val isLocating: Boolean = false,
    val validationError: String? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val savedAddress: Address? = null,
)
