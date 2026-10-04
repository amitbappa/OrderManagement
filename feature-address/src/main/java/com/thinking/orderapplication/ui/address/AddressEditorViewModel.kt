package com.thinking.orderapplication.ui.address

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.domain.model.AddressInput
import com.thinking.orderapplication.domain.repository.AddressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddressEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: AddressRepository,
) : ViewModel() {
    private val requestedId: Long = savedStateHandle[ADDRESS_ID_KEY] ?: NEW_ADDRESS_ID
    private val _uiState = MutableStateFlow(AddressEditorUiState(
        isLoading = requestedId != NEW_ADDRESS_ID,
        addressId = requestedId.takeIf { it != NEW_ADDRESS_ID },
    ))
    val uiState: StateFlow<AddressEditorUiState> = _uiState.asStateFlow()

    init { if (requestedId != NEW_ADDRESS_ID) loadAddress() }

    fun loadAddress() {
        _uiState.value = AddressEditorUiState(isLoading = true, addressId = requestedId)
        viewModelScope.launch {
            when (val result = repository.getAddress(requestedId)) {
                is ApiResult.Success -> populate(result.data)
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
            }
        }
    }

    private fun populate(a: Address) = _uiState.update {
        it.copy(
            isLoading = false,
            addressId = a.id,
            fullName = a.fullName,
            phone = a.phone,
            addressLine1 = a.addressLine1,
            addressLine2 = a.addressLine2.orEmpty(),
            city = a.city,
            state = a.state,
            postalCode = a.postalCode,
            country = a.country,
            type = a.type,
            defaultAddress = a.isDefault,
            latitude = a.latitude,
            longitude = a.longitude,
            coordinatesPersisted = a.latitude != null && a.longitude != null,
            coordinateSaveUnconfirmed = false,
            savedAddress = null,
        )
    }
    fun beginLocationCapture() = _uiState.update {
        it.copy(isLocating = true, locationMessage = "Getting a current GPS fix…")
    }
    fun setLocation(latitude: Double, longitude: Double) = _uiState.update {
        it.copy(latitude = latitude, longitude = longitude, coordinatesPersisted = false,
            coordinateSaveUnconfirmed = false, locationMessage = null, isLocating = false)
    }
    fun locationUnavailable(message: String) = _uiState.update { it.copy(locationMessage = message, isLocating = false) }
    fun update(field: String, value: String) = _uiState.update { s -> when (field) {
        "fullName" -> s.copy(fullName = value); "phone" -> s.copy(phone = value); "line1" -> s.copy(addressLine1 = value); "line2" -> s.copy(addressLine2 = value); "city" -> s.copy(city = value); "state" -> s.copy(state = value); "postal" -> s.copy(postalCode = value); "country" -> s.copy(country = value); else -> s
    }.copy(validationError = null) }
    fun setType(type: String) { if (type in TYPES) _uiState.update { it.copy(type = type) } }
    fun setDefault(value: Boolean) = _uiState.update { it.copy(defaultAddress = value) }

    fun save() {
        val s = _uiState.value
        if (s.isSaving || s.isLocating) return
        val error = validate(s)
        if (error != null) { _uiState.update { it.copy(validationError = error) }; return }
        if ((s.latitude == null) != (s.longitude == null)) {
            _uiState.update { it.copy(validationError = "Precise location needs both coordinates.") }
            return
        }
        val request = AddressInput(s.fullName, s.phone, s.addressLine1, s.addressLine2.takeIf(String::isNotBlank), s.city, s.state, s.postalCode, s.country, s.type, s.defaultAddress, s.latitude, s.longitude)
        _uiState.update { it.copy(isSaving = true, errorMessage = null, savedAddress = null,
            coordinateSaveUnconfirmed = false) }
        viewModelScope.launch {
            val result = s.addressId?.let { repository.updateAddress(it, request) } ?: repository.createAddress(request)
            when (result) {
                is ApiResult.Success -> {
                    val mutation = result.data
                    val expectedPair = s.latitude != null && s.longitude != null
                    val mutationHasPair = mutation.latitude != null && mutation.longitude != null
                    val readBack = repository.getAddress(mutation.id)
                    when (readBack) {
                        is ApiResult.Success -> {
                            val persisted = readBack.data
                            val readBackHasPair = persisted.latitude != null && persisted.longitude != null
                            val pairMatchesRequest = !expectedPair || (
                                mutationHasPair && readBackHasPair &&
                                    persisted.latitude == s.latitude && persisted.longitude == s.longitude
                                )
                            if (!pairMatchesRequest) {
                                _uiState.update {
                                    it.copy(isSaving = false, coordinatesPersisted = false,
                                        coordinateSaveUnconfirmed = true,
                                        errorMessage = "The address saved, but its precise location could not be confirmed. Please try again.")
                                }
                            } else {
                                _uiState.update { it.copy(isSaving = false, errorMessage = null) }
                                populate(persisted)
                                _uiState.update { it.copy(savedAddress = persisted) }
                            }
                        }
                        is ApiResult.Error -> _uiState.update {
                            it.copy(isSaving = false, coordinatesPersisted = false,
                                coordinateSaveUnconfirmed = expectedPair,
                                errorMessage = "The address saved, but could not be reloaded to confirm it. ${readBack.message}")
                        }
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSaving = false, errorMessage = result.message) }
            }
        }
    }

    private fun validate(s: AddressEditorUiState): String? = when {
        s.fullName.isBlank() -> "Full name is required."
        s.fullName.length > 100 -> "Full name must not exceed 100 characters."
        !PHONE.matches(s.phone) -> "Invalid phone number."
        s.addressLine1.isBlank() -> "Address line 1 is required."
        s.addressLine1.length > 255 || s.addressLine2.length > 255 -> "Address lines must not exceed 255 characters."
        s.city.isBlank() || s.state.isBlank() || s.country.isBlank() -> "City, state, and country are required."
        s.city.length > 100 || s.state.length > 100 || s.country.length > 100 -> "City, state, and country must not exceed 100 characters."
        s.postalCode.isBlank() -> "Postal code is required."
        s.postalCode.length > 20 -> "Postal code must not exceed 20 characters."
        else -> null
    }

    companion object {
        const val ADDRESS_ID_KEY = "addressId"
        const val NEW_ADDRESS_ID = -1L
        val TYPES = listOf("HOME", "WORK", "OTHER")
        val PHONE = Regex("^[0-9+\\-() ]{7,20}$")
    }
}
