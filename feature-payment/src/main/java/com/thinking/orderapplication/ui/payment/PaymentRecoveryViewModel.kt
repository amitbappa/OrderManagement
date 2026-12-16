package com.thinking.orderapplication.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.local.LegacyPaymentVerification
import com.thinking.orderapplication.data.local.PaymentSessionStore
import com.thinking.orderapplication.data.local.PendingPaymentIds
import com.thinking.orderapplication.data.local.SessionPendingPayment
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.common.ApiErrorKind
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.PaymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class PaymentRecoveryViewModel @Inject constructor(
    private val store: PaymentSessionStore,
    private val orders: OrderRepository,
    private val payments: PaymentRepository,
) : ViewModel() {
    val pending = store.pending.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private var observingSessions = false
    private var navigationGeneration: SessionGeneration? = null
    private val navigatedPayments = mutableSetOf<Pair<Long, Long>>()
    private val departedOrders = mutableSetOf<Pair<Long, OrderChannel>>()

    // The root calls this on the main thread. One observer owns the retry budget across recompositions.
    fun observeLegacyRecovery(fixedChannel: OrderChannel? = null) {
        if (observingSessions) return
        observingSessions = true
        viewModelScope.launch {
            store.sessionGenerations.collectLatest { generation ->
                if (generation != null) recoverLegacy(generation, fixedChannel)
            }
        }
    }

    private suspend fun recoverLegacy(generation: SessionGeneration, fixedChannel: OrderChannel?) {
        withContext(generation) {
            for (retryDelay in RETRY_DELAYS_MS) {
                val shouldRetry = store.migrateLegacy(generation) { verify(it, fixedChannel) }
                if (!shouldRetry) return@withContext
                delay(retryDelay)
            }
            store.migrateLegacy(generation) { verify(it, fixedChannel) }
        }
    }

    private suspend fun verify(candidate: PendingPaymentIds, fixedChannel: OrderChannel?): LegacyPaymentVerification {
        val requestedChannel = fixedChannel ?: candidate.channel
        if (candidate.channel != null && candidate.channel != requestedChannel) {
            return LegacyPaymentVerification.Rejected
        }
        val order = when (val result = orders.getOrderDetails(candidate.orderId, requestedChannel)) {
            is ApiResult.Error -> return result.verificationFailure()
            is ApiResult.Success -> result.data
        }
        val verifiedChannel = order.orderChannel.takeUnless { it == OrderChannel.UNKNOWN } ?: requestedChannel
        if (order.id != candidate.orderId || verifiedChannel == null ||
            (requestedChannel != null && verifiedChannel != requestedChannel)
        ) {
            return LegacyPaymentVerification.Rejected
        }
        return when (val result = payments.getForOrder(candidate.orderId)) {
            is ApiResult.Error -> result.verificationFailure()
            is ApiResult.Success -> if (result.data.id == candidate.paymentId && result.data.orderId == candidate.orderId) {
                LegacyPaymentVerification.Verified(verifiedChannel)
            } else {
                LegacyPaymentVerification.Rejected
            }
        }
    }

    private fun ApiResult.Error.verificationFailure(): LegacyPaymentVerification {
        val retryable = when (statusCode) {
            null -> kind == null || kind == ApiErrorKind.NETWORK || kind == ApiErrorKind.SERVER
            408, 429, in 500..599 -> true
            else -> false
        }
        return if (retryable) LegacyPaymentVerification.Retry else LegacyPaymentVerification.Rejected
    }

    suspend fun navigateIfCurrent(context: SessionPendingPayment, navigate: () -> Unit) {
        store.navigateIfCurrent(context) publish@{
            useNavigationGeneration(context.generation)
            val channel = context.ids.channel ?: return@publish
            if ((context.ids.orderId to channel) !in departedOrders &&
                navigatedPayments.add(context.ids.orderId to context.ids.paymentId)
            ) {
                navigate()
            }
        }
    }

    /** Called inside the account publication lock. The persisted pending payment stays recoverable. */
    fun paymentLeft(generation: SessionGeneration, orderId: Long, channel: OrderChannel) {
        useNavigationGeneration(generation)
        departedOrders.add(orderId to channel)
    }

    private fun useNavigationGeneration(generation: SessionGeneration) {
        if (navigationGeneration == generation) return
        navigationGeneration = generation
        navigatedPayments.clear()
        departedOrders.clear()
    }

    private companion object {
        val RETRY_DELAYS_MS = listOf(2_000L, 8_000L, 20_000L, 60_000L)
    }
}
