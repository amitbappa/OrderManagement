package com.thinking.orderapplication.ui.auth.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.repository.AuthRepository
import com.thinking.orderapplication.ui.auth.validateEmail
import com.thinking.orderapplication.domain.common.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChanged(value: String) = update { copy(name = value, nameError = null) }
    fun onPhoneChanged(value: String) = update { copy(phone = value, phoneError = null) }
    fun onEmailChanged(value: String) = update { copy(email = value, emailError = null) }
    fun onPasswordChanged(value: String) = update { copy(password = value, passwordError = null) }

    fun register() {
        val current = _uiState.value
        val nameError = if (current.name.isBlank()) "Name is required" else null
        val phoneError = when {
            current.phone.isBlank() -> "Phone number is required"
            current.phone.length !in 10..15 -> "Phone number must be between 10 and 15 digits"
            else -> null
        }
        val emailError = validateEmail(current.email)
        val passwordError = when {
            current.password.isBlank() -> "Password is required"
            current.password.length < 6 -> "Password must have at least 6 characters"
            else -> null
        }
        if (listOf(nameError, phoneError, emailError, passwordError).any { it != null }) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    phoneError = phoneError,
                    emailError = emailError,
                    passwordError = passwordError,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (
                val result = authRepository.register(
                    name = current.name.trim(),
                    phone = current.phone.trim(),
                    email = current.email.trim(),
                    password = current.password,
                )
            ) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, isRegistered = true)
                }

                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    private fun update(transform: RegisterUiState.() -> RegisterUiState) {
        _uiState.update { it.transform().copy(errorMessage = null) }
    }
}
