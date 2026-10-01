package com.thinking.orderapplication.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.data.local.PaymentSessionStore
import dagger.hilt.android.lifecycle.HiltViewModel
import com.thinking.orderapplication.data.local.PendingPaymentIds
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaymentRecoveryViewModel @Inject constructor(store: PaymentSessionStore) : ViewModel() {
    val pending = store.pending.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private var consumed: PendingPaymentIds? = null

    fun next(context: PendingPaymentIds?): PendingPaymentIds? = context?.takeUnless { it == consumed }

    fun consumed(context: PendingPaymentIds) {
        consumed = context
    }
}
