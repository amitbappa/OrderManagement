package com.thinking.orderapplication.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.notification.AppNotification
import com.thinking.orderapplication.domain.notification.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationInboxUiState(
    val notifications: List<AppNotification> = emptyList(),
    val unreadCount: Long = 0,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val lastPage: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class NotificationInboxViewModel @Inject constructor(
    private val repository: NotificationRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(NotificationInboxUiState())
    val state: StateFlow<NotificationInboxUiState> = mutableState.asStateFlow()
    private var page = 0

    init { refresh() }

    fun refresh() {
        page = 0
        mutableState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.list(0)) {
                is ApiResult.Success -> mutableState.update {
                    it.copy(notifications = result.data.notifications, loading = false,
                        lastPage = result.data.last, error = null)
                }
                is ApiResult.Error -> mutableState.update { it.copy(loading = false, error = result.message) }
            }
            refreshUnreadCount()
        }
    }

    fun loadMore() {
        if (state.value.loadingMore || state.value.lastPage) return
        mutableState.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            when (val result = repository.list(page + 1)) {
                is ApiResult.Success -> {
                    page = result.data.page
                    mutableState.update { current ->
                        current.copy(notifications = (current.notifications + result.data.notifications)
                            .distinctBy(AppNotification::id), loadingMore = false,
                            lastPage = result.data.last, error = null)
                    }
                }
                is ApiResult.Error -> mutableState.update { it.copy(loadingMore = false, error = result.message) }
            }
        }
    }

    fun markRead(notification: AppNotification, onOpenOrder: (AppNotification) -> Unit) {
        onOpenOrder(notification)
        if (notification.read) return
        viewModelScope.launch {
            if (repository.markRead(notification.id) is ApiResult.Success) {
                mutableState.update { current ->
                    current.copy(
                        notifications = current.notifications.map {
                            if (it.id == notification.id) it.copy(read = true) else it
                        },
                        unreadCount = (current.unreadCount - 1).coerceAtLeast(0),
                    )
                }
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            if (repository.markAllRead() is ApiResult.Success) {
                mutableState.update { current ->
                    current.copy(notifications = current.notifications.map { it.copy(read = true) }, unreadCount = 0)
                }
            }
        }
    }

    private suspend fun refreshUnreadCount() {
        when (val result = repository.unreadCount()) {
            is ApiResult.Success -> mutableState.update { it.copy(unreadCount = result.data) }
            is ApiResult.Error -> Unit
        }
    }
}
