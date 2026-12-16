package com.thinking.orderapplication.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.local.PaymentSessionStore
import com.thinking.orderapplication.data.local.SessionPendingPayment
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.PaymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

@HiltViewModel
class PaymentRecoveryViewModel @Inject constructor(
    private val store: PaymentSessionStore,
    private val orders: OrderRepository,
    private val payments: PaymentRepository,
) : ViewModel() {
    val pending = store.pending.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private var consumed: SessionPendingPayment? = null

    suspend fun restoreLegacy(sessionId: String, fixedChannel: OrderChannel? = null) {
        val generation = SessionGeneration(sessionId)
        store.migrateLegacy(generation) { candidate ->
            withContext(generation) {
                val channel = fixedChannel ?: candidate.channel
                if (candidate.channel != null && channel != candidate.channel) return@withContext null
                val order = (orders.getOrderDetails(candidate.orderId, channel) as? ApiResult.Success)?.data
                if (order?.id != candidate.orderId) return@withContext null
                val payment = (payments.getForOrder(candidate.orderId) as? ApiResult.Success)?.data
                if (payment?.id != candidate.paymentId || payment.orderId != candidate.orderId) return@withContext null
                order.orderChannel.takeUnless { it == OrderChannel.UNKNOWN } ?: channel
            }
        }
    }

    suspend fun navigateIfCurrent(context: SessionPendingPayment, navigate: () -> Unit) {
        store.navigateIfCurrent(context) {
            if (consumed != context) {
                navigate()
                consumed = context
            }
        }
    }
}
