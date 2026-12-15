package com.thinking.orderapplication.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.local.HomeSession
import com.thinking.orderapplication.data.local.TokenManager
import com.thinking.orderapplication.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val tokenManager: TokenManager,
    private val authRepository: AuthRepository,
) : ViewModel() {
    val sessionState: StateFlow<SessionState> = tokenManager.token
        .map { token ->
            if (token.isNullOrBlank()) SessionState.SignedOut else SessionState.SignedIn
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SessionState.Loading,
        )

    val homeSession: StateFlow<HomeSession?> = tokenManager.homeSession.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    fun saveHomePreview(sessionId: String, channel: OrderChannel, onlyIfMissing: Boolean = false) {
        viewModelScope.launch { tokenManager.saveHomePreview(sessionId, channel, onlyIfMissing) }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }
}

enum class SessionState {
    Loading,
    SignedOut,
    SignedIn,
}
