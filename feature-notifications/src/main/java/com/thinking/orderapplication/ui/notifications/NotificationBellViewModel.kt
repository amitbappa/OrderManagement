package com.thinking.orderapplication.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.notification.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationBellViewModel @Inject constructor(
    private val repository: NotificationRepository,
) : ViewModel() {
    private val mutableUnreadCount = MutableStateFlow(0L)
    val unreadCount: StateFlow<Long> = mutableUnreadCount.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val result = repository.unreadCount()
            if (result is ApiResult.Success) mutableUnreadCount.value = result.data
        }
    }
}
