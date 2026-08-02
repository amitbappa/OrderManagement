package com.thinking.orderapplication.data.local

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Singleton

private val Context.paymentDataStore by preferencesDataStore("payment_session")
data class PendingPaymentIds(val paymentId: Long, val orderId: Long)

@Singleton class PaymentSessionStore @Inject constructor(@param:ApplicationContext private val context: Context) {
    val pending: Flow<PendingPaymentIds?> = context.paymentDataStore.data.map { p ->
        val payment = p[PAYMENT_ID]; val order = p[ORDER_ID]
        if (payment != null && order != null) PendingPaymentIds(payment, order) else null
    }
    suspend fun save(paymentId: Long, orderId: Long) = context.paymentDataStore.edit { it[PAYMENT_ID] = paymentId; it[ORDER_ID] = orderId }.let {}
    suspend fun clear() = context.paymentDataStore.edit { it.remove(PAYMENT_ID); it.remove(ORDER_ID) }.let {}
    suspend fun current() = pending.first()
    private companion object { val PAYMENT_ID = longPreferencesKey("payment_id"); val ORDER_ID = longPreferencesKey("order_id") }
}
