package com.thinking.orderapplication.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.repository.ProfileRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.auth.AccountLocalStateReset
import com.thinking.orderapplication.domain.auth.clearAccountState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: ProfileRepository,
    private val accountLocalStateReset: AccountLocalStateReset,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init { loadProfile() }

    fun loadProfile(refresh: Boolean = false) {
        _uiState.update { it.copy(isLoading = !refresh, isRefreshing = refresh, errorMessage = null) }
        viewModelScope.launch {
            when (val result = repository.getProfile()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, isRefreshing = false, profile = result.data)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, isRefreshing = false, errorMessage = result.message)
                }
            }
        }
    }

    fun startEditing() {
        val profile = _uiState.value.profile ?: return
        _uiState.update {
            it.copy(
                isEditing = true,
                name = profile.name,
                email = profile.email,
                phone = profile.phone,
                errorMessage = null,
                successMessage = null,
            )
        }
    }

    fun cancelEditing() { if (!_uiState.value.isSaving) _uiState.update { it.copy(isEditing = false) } }
    fun updateName(value: String) = _uiState.update { it.copy(name = value, nameError = null) }
    fun updateEmail(value: String) = _uiState.update { it.copy(email = value, emailError = null) }
    fun updatePhone(value: String) = _uiState.update { it.copy(phone = value, phoneError = null) }

    fun saveProfile() {
        val state = _uiState.value
        if (state.isSaving) return
        val nameError = when { state.name.isBlank() -> "Name is required."; state.name.length > 100 -> "Name must not exceed 100 characters."; else -> null }
        val emailError = when { state.email.isBlank() -> "Email is required."; state.email.length > 150 -> "Email must not exceed 150 characters."; !EMAIL.matches(state.email) -> "Email should be valid."; else -> null }
        val phoneError = if (!PHONE.matches(state.phone)) "Invalid phone number." else null
        if (nameError != null || emailError != null || phoneError != null) {
            _uiState.update { it.copy(nameError = nameError, emailError = emailError, phoneError = phoneError) }
            return
        }
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = repository.updateProfile(state.name, state.email, state.phone)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isSaving = false, isEditing = false, profile = result.data, successMessage = "Profile updated.")
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSaving = false, errorMessage = result.message) }
            }
        }
    }

    fun beginAccountDeletion() = _uiState.update {
        it.copy(deletionState = AccountDeletionUiState.Confirming, deletionError = null)
    }

    fun cancelAccountDeletion() {
        if (_uiState.value.deletionState != AccountDeletionUiState.Submitting) {
            _uiState.update { it.copy(deletionState = AccountDeletionUiState.Idle, deletionError = null) }
        }
    }

    fun deleteAccount(currentPassword: String) {
        if (_uiState.value.deletionState == AccountDeletionUiState.Submitting) return
        if (currentPassword.isBlank()) {
            _uiState.update { it.copy(deletionError = "Current password is required.") }
            return
        }
        _uiState.update { it.copy(deletionState = AccountDeletionUiState.Submitting, deletionError = null) }
        viewModelScope.launch {
            when (val result = repository.deleteAccount(currentPassword)) {
                is ApiResult.Success -> {
                    accountLocalStateReset.clearAccountState()
                    _uiState.update { it.copy(deletionState = AccountDeletionUiState.Success) }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(deletionState = AccountDeletionUiState.Confirming, deletionError = result.message)
                }
            }
        }
    }

    private companion object {
        val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
        val PHONE = Regex("^[0-9+\\-() ]{7,20}$")
    }
}
