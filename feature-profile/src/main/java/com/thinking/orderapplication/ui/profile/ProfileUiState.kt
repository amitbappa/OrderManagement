package com.thinking.orderapplication.ui.profile

import com.thinking.orderapplication.domain.model.UserProfile

data class ProfileUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val profile: UserProfile? = null,
    val errorMessage: String? = null,
    val isEditing: Boolean = false,
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val isSaving: Boolean = false,
    val successMessage: String? = null,
    val deletionState: AccountDeletionUiState = AccountDeletionUiState.Idle,
    val deletionError: String? = null,
)

enum class AccountDeletionUiState { Idle, Confirming, Submitting, Success }
