package com.thinking.orderapplication.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.auth.MarketCheckoutSession
import com.thinking.orderapplication.domain.model.MarketCheckoutScope
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.paymentDataStore by preferencesDataStore("payment_session")

data class PendingPaymentIds(
    val paymentId: Long,
    val orderId: Long,
    val channel: OrderChannel?,
    val providerOrderId: String?,
    val acknowledgedFailure: String? = null,
)

data class SessionPendingPayment(val generation: SessionGeneration, val ids: PendingPaymentIds)

sealed interface LegacyPaymentVerification {
    data class Verified(val channel: OrderChannel) : LegacyPaymentVerification
    data object Retry : LegacyPaymentVerification
    data object Rejected : LegacyPaymentVerification
}

@Singleton
class PaymentSessionStore internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val tokens: TokenManager,
) : MarketCheckoutSession {
    @Inject
    constructor(@ApplicationContext context: Context, tokens: TokenManager) :
        this(context.paymentDataStore, tokens)

    val sessionGenerations = tokens.homeSession
        .map { it.id?.let(::SessionGeneration) }
        .distinctUntilChanged()

    val pending = combine(dataStore.data, sessionGenerations) { _, session ->
        session?.let { generation ->
            current(generation)?.let { SessionPendingPayment(generation, it) }
        }
    }.distinctUntilChanged()

    suspend fun current(generation: SessionGeneration): PendingPaymentIds? =
        tokens.withCurrentSession(generation) { dataStore.data.first().ownedBy(generation) }

    override val pendingMarketCheckout = combine(dataStore.data, sessionGenerations) { _, session ->
        session?.let { marketCheckout(it) }
    }.distinctUntilChanged()

    override suspend fun marketCheckout(generation: SessionGeneration): MarketCheckoutScope? =
        tokens.withCurrentSession(generation) { dataStore.data.first().marketScope(generation) }

    override suspend fun beginMarketCheckout(generation: SessionGeneration, scope: MarketCheckoutScope): Boolean =
        tokens.withCurrentSession(generation) {
            var accepted = false
            dataStore.edit { preferences ->
                val existing = preferences.marketScope(generation)
                val payment = preferences.ownedBy(generation) ?: preferences.legacyPending()
                if (existing == scope) {
                    accepted = payment == null || payment.orderId == preferences[MARKET_ORDER_ID]
                } else if (existing == null && payment == null) {
                    preferences.removeMarketCheckout()
                    preferences[MARKET_SESSION] = generation.id
                    preferences[MARKET_STORE_ID] = scope.storeId
                    preferences[MARKET_CART_ID] = scope.cartId
                    accepted = true
                }
            }
            accepted
        } == true

    override suspend fun bindMarketOrder(generation: SessionGeneration, scope: MarketCheckoutScope, orderId: Long) {
        tokens.withCurrentSession(generation) {
            dataStore.edit { if (it.marketScope(generation) == scope) it[MARKET_ORDER_ID] = orderId }
        }
    }

    override suspend fun clearMarketCheckout(generation: SessionGeneration, scope: MarketCheckoutScope) {
        tokens.withCurrentSession(generation) {
            dataStore.edit { if (it.marketScope(generation) == scope) it.removeMarketCheckout() }
        }
    }

    suspend fun save(
        generation: SessionGeneration,
        paymentId: Long,
        orderId: Long,
        channel: OrderChannel,
        providerOrderId: String? = null,
        verifiedFailure: String? = null,
    ) {
        tokens.withCurrentSession(generation) {
            dataStore.edit { preferences ->
                val existing = preferences.ownedBy(generation) ?: preferences.legacyPending()
                val sameAttempt = existing?.takeIf {
                    it.paymentId == paymentId && it.orderId == orderId && (it.channel == null || it.channel == channel)
                }
                preferences.write(
                    generation,
                    PendingPaymentIds(
                        paymentId, orderId, channel,
                        providerOrderId?.takeIf(String::isNotBlank) ?: sameAttempt?.providerOrderId,
                        sameAttempt?.acknowledgedFailure?.takeIf { it == verifiedFailure },
                    ),
                )
            }
        }
    }

    suspend fun acknowledgeFailure(
        generation: SessionGeneration,
        paymentId: Long,
        orderId: Long,
        channel: OrderChannel,
        failure: String,
    ) {
        tokens.withCurrentSession(generation) {
            dataStore.edit { preferences ->
                val current = preferences.ownedBy(generation)
                if (current?.paymentId == paymentId && current.orderId == orderId && current.channel == channel) {
                    preferences[ACKNOWLEDGED_FAILURE] = failure
                }
            }
        }
    }

    /** A verified PENDING response retires the previous failure on this exact owned record. */
    suspend fun clearFailureAcknowledgment(payment: SessionPendingPayment): SessionPendingPayment? =
        tokens.withCurrentSession(payment.generation) {
            val updated = payment.copy(ids = payment.ids.copy(acknowledgedFailure = null))
            var matched = false
            dataStore.edit { preferences ->
                if (preferences.ownedBy(payment.generation) == payment.ids) {
                    preferences.remove(ACKNOWLEDGED_FAILURE)
                    matched = true
                }
            }
            updated.takeIf { matched }
        }

    /** Retire only the exact record verified by startup, without affecting a newer attempt. */
    suspend fun clearVerified(payment: SessionPendingPayment) {
        tokens.withCurrentSession(payment.generation) {
            dataStore.edit { preferences ->
                if (preferences.ownedBy(payment.generation) == payment.ids) {
                    preferences.removePending()
                    preferences.removeMarketOrder(payment.generation, payment.ids.orderId)
                }
            }
        }
    }

    suspend fun clear(generation: SessionGeneration, paymentId: Long, orderId: Long, channel: OrderChannel) {
        tokens.withCurrentSession(generation) {
            dataStore.edit { preferences ->
                val existing = preferences.ownedBy(generation) ?: preferences.legacyPending()
                if (existing?.paymentId == paymentId && existing.orderId == orderId &&
                    (existing.channel == null || existing.channel == channel)) {
                    preferences.removePending()
                    preferences.removeMarketOrder(generation, orderId)
                }
            }
        }
    }

    internal suspend fun clear() {
        dataStore.edit {
            it.removePending()
            it.removeMarketCheckout()
        }
    }

    /** Returns true only when the same unverified record is still eligible for another attempt. */
    suspend fun migrateLegacy(
        generation: SessionGeneration,
        verify: suspend (PendingPaymentIds) -> LegacyPaymentVerification,
    ): Boolean {
        val candidate = tokens.withCurrentSession(generation) {
            dataStore.data.first().legacyPending()
        } ?: return false
        return when (val result = verify(candidate)) {
            LegacyPaymentVerification.Rejected -> false
            LegacyPaymentVerification.Retry -> tokens.withCurrentSession(generation) {
                dataStore.data.first().legacyPending() == candidate
            } == true
            is LegacyPaymentVerification.Verified -> {
                tokens.withCurrentSession(generation) {
                    dataStore.edit { preferences ->
                        if (preferences.legacyPending() == candidate) {
                            preferences.write(generation, candidate.copy(channel = result.channel))
                        }
                    }
                }
                false
            }
        }
    }

    suspend fun navigateIfCurrent(payment: SessionPendingPayment, navigate: () -> Unit) {
        tokens.withCurrentSession(payment.generation) {
            val current = dataStore.data.first().ownedBy(payment.generation)
            currentCoroutineContext().ensureActive()
            if (current == payment.ids) navigate()
        }
    }

    private fun Preferences.ownedBy(generation: SessionGeneration) =
        pendingIds().takeIf { this[SESSION_GENERATION] == generation.id }

    private fun Preferences.marketScope(generation: SessionGeneration): MarketCheckoutScope? {
        if (this[MARKET_SESSION] != generation.id) return null
        val storeId = this[MARKET_STORE_ID]?.takeIf { it > 0 } ?: return null
        val cartId = this[MARKET_CART_ID]?.takeIf { it > 0 } ?: return null
        return MarketCheckoutScope(storeId, cartId)
    }

    private fun MutablePreferences.removeMarketOrder(generation: SessionGeneration, orderId: Long) {
        if (this[MARKET_SESSION] == generation.id && this[MARKET_ORDER_ID] == orderId) removeMarketCheckout()
    }

    private fun MutablePreferences.removeMarketCheckout() {
        remove(MARKET_SESSION)
        remove(MARKET_STORE_ID)
        remove(MARKET_CART_ID)
        remove(MARKET_ORDER_ID)
    }

    private fun Preferences.legacyPending() = pendingIds().takeIf { this[SESSION_GENERATION] == null }

    private fun Preferences.pendingIds(): PendingPaymentIds? {
        val payment = this[PAYMENT_ID] ?: return null
        val order = this[ORDER_ID] ?: return null
        val channel = OrderChannel.entries.firstOrNull { it.name == this[ORDER_CHANNEL] && it != OrderChannel.UNKNOWN }
        // The earlier candidate appended a row timestamp to the reference. Existing
        // acknowledgments still identify the same payment after upgrading.
        val acknowledgedReference = this[ACKNOWLEDGED_FAILURE]?.substringBefore('|')
        return PendingPaymentIds(payment, order, channel, this[PROVIDER_ORDER_ID], acknowledgedReference)
    }

    private fun MutablePreferences.write(generation: SessionGeneration, ids: PendingPaymentIds) {
        this[SESSION_GENERATION] = generation.id
        this[PAYMENT_ID] = ids.paymentId
        this[ORDER_ID] = ids.orderId
        ids.channel?.let { this[ORDER_CHANNEL] = it.name } ?: remove(ORDER_CHANNEL)
        ids.providerOrderId?.let { this[PROVIDER_ORDER_ID] = it } ?: remove(PROVIDER_ORDER_ID)
        ids.acknowledgedFailure?.let { this[ACKNOWLEDGED_FAILURE] = it } ?: remove(ACKNOWLEDGED_FAILURE)
    }

    private fun MutablePreferences.removePending() {
        remove(SESSION_GENERATION)
        remove(PAYMENT_ID)
        remove(ORDER_ID)
        remove(ORDER_CHANNEL)
        remove(PROVIDER_ORDER_ID)
        remove(ACKNOWLEDGED_FAILURE)
    }

    private companion object {
        val SESSION_GENERATION = stringPreferencesKey("session_generation")
        val PAYMENT_ID = longPreferencesKey("payment_id")
        val ORDER_ID = longPreferencesKey("order_id")
        val ORDER_CHANNEL = stringPreferencesKey("order_channel")
        val PROVIDER_ORDER_ID = stringPreferencesKey("provider_order_id")
        val ACKNOWLEDGED_FAILURE = stringPreferencesKey("acknowledged_failure")
        val MARKET_SESSION = stringPreferencesKey("market_checkout_session")
        val MARKET_STORE_ID = longPreferencesKey("market_checkout_store_id")
        val MARKET_CART_ID = longPreferencesKey("market_checkout_cart_id")
        val MARKET_ORDER_ID = longPreferencesKey("market_checkout_order_id")
    }
}
