package com.thinking.orderapplication.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.data.local.PaymentSessionStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaymentRecoveryViewModel @Inject constructor(store: PaymentSessionStore) : ViewModel() {
    private val _orderId = MutableStateFlow<Long?>(null)
    val orderId = _orderId.asStateFlow()
    init { viewModelScope.launch { _orderId.value = store.current()?.orderId } }
    fun consumed() { _orderId.value = null }
}
