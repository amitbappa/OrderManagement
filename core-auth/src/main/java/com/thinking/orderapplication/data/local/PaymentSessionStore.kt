package com.thinking.orderapplication.data.local

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Singleton
import com.thinking.orderapplication.config.OrderChannel

private val Context.paymentDataStore by preferencesDataStore("payment_session")
data class PendingPaymentIds(
    val paymentId: Long,
    val orderId: Long,
    val channel: OrderChannel?,
    val providerOrderId: String?,
)

@Singleton class PaymentSessionStore @Inject constructor(@param:ApplicationContext private val context: Context) {
    val pending: Flow<PendingPaymentIds?> = context.paymentDataStore.data.map { p ->
        val payment = p[PAYMENT_ID]; val order = p[ORDER_ID]
        val channel = p[ORDER_CHANNEL]?.let { value ->
            OrderChannel.entries.firstOrNull { it.name == value && it != OrderChannel.UNKNOWN }
        }
        if (payment != null && order != null) {
            PendingPaymentIds(payment, order, channel, p[PROVIDER_ORDER_ID])
        } else null
    }
    suspend fun save(
        paymentId: Long,
        orderId: Long,
        channel: OrderChannel? = null,
        providerOrderId: String? = null,
    ) = context.paymentDataStore.edit {
        val samePayment = it[PAYMENT_ID] == paymentId && it[ORDER_ID] == orderId
        it[PAYMENT_ID] = paymentId
        it[ORDER_ID] = orderId
        if (channel == null || channel == OrderChannel.UNKNOWN) it.remove(ORDER_CHANNEL)
        else it[ORDER_CHANNEL] = channel.name
        when {
            !providerOrderId.isNullOrBlank() -> it[PROVIDER_ORDER_ID] = providerOrderId
            !samePayment -> it.remove(PROVIDER_ORDER_ID)
        }
    }.let {}
    suspend fun clear() = context.paymentDataStore.edit {
        it.remove(PAYMENT_ID)
        it.remove(ORDER_ID)
        it.remove(ORDER_CHANNEL)
        it.remove(PROVIDER_ORDER_ID)
    }.let {}
    suspend fun current() = pending.first()
    private companion object {
        val PAYMENT_ID = longPreferencesKey("payment_id")
        val ORDER_ID = longPreferencesKey("order_id")
        val ORDER_CHANNEL = stringPreferencesKey("order_channel")
        val PROVIDER_ORDER_ID = stringPreferencesKey("provider_order_id")
    }
}
