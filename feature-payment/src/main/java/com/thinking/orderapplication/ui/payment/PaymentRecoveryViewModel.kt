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
import com.thinking.orderapplication.domain.model.Payment
import com.thinking.orderapplication.domain.model.PaymentStatus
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
    private val navigatedPayments = mutableSetOf<Triple<OrderChannel, Long, Long>>()
    private var freshPaymentEntry: String? = null
    private var startupSession: String? = null
    private var startupEntry: String? = null
    private var leftStartup = false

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
                val shouldRetry = store.migrateLegacy(generation) { verifyLegacy(it, fixedChannel) }
                if (!shouldRetry) return@withContext
                delay(retryDelay)
            }
            store.migrateLegacy(generation) { verifyLegacy(it, fixedChannel) }
        }
    }

    private suspend fun verifyLegacy(candidate: PendingPaymentIds, fixedChannel: OrderChannel?): LegacyPaymentVerification =
        when (val result = verify(candidate, fixedChannel)) {
            is Verification.Verified -> LegacyPaymentVerification.Verified(result.channel)
            Verification.Retry -> LegacyPaymentVerification.Retry
            Verification.Rejected -> LegacyPaymentVerification.Rejected
        }

    private suspend fun verify(candidate: PendingPaymentIds, fixedChannel: OrderChannel?): Verification {
        val requestedChannel = fixedChannel ?: candidate.channel
        if (candidate.channel != null && candidate.channel != requestedChannel) {
            return Verification.Rejected
        }
        val order = when (val result = orders.getOrderDetails(candidate.orderId, requestedChannel)) {
            is ApiResult.Error -> return result.verificationFailure()
            is ApiResult.Success -> result.data
        }
        val verifiedChannel = order.orderChannel.takeUnless { it == OrderChannel.UNKNOWN } ?: requestedChannel
        if (order.id != candidate.orderId || verifiedChannel == null ||
            (requestedChannel != null && verifiedChannel != requestedChannel)
        ) {
            return Verification.Rejected
        }
        return when (val result = payments.getForOrder(candidate.orderId)) {
            is ApiResult.Error -> result.verificationFailure()
            is ApiResult.Success -> if (result.data.id == candidate.paymentId && result.data.orderId == candidate.orderId) {
                Verification.Verified(verifiedChannel, result.data)
            } else {
                Verification.Rejected
            }
        }
    }

    private fun ApiResult.Error.verificationFailure(): Verification {
        val retryable = when (statusCode) {
            null -> kind == null || kind == ApiErrorKind.NETWORK || kind == ApiErrorKind.SERVER
            408, 429, in 500..599 -> true
            else -> false
        }
        return if (retryable) Verification.Retry else Verification.Rejected
    }

    suspend fun restoreIfCurrent(
        context: SessionPendingPayment,
        canNavigate: () -> Boolean,
        navigate: () -> Unit,
    ) = withContext(context.generation) {
        val channel = context.ids.channel ?: return@withContext
        val key = Triple(channel, context.ids.orderId, context.ids.paymentId)
        if (navigationGeneration == context.generation && key in navigatedPayments) {
            return@withContext
        }
        for (retryDelay in RETRY_DELAYS_MS + 0L) {
            if (!canNavigate() || store.current(context.generation) != context.ids) return@withContext
            when (val result = verify(context.ids, channel)) {
                Verification.Rejected -> return@withContext
                Verification.Retry -> if (retryDelay > 0L) delay(retryDelay)
                is Verification.Verified -> {
                    val payment = result.payment
                    if (payment.status == PaymentStatus.SUCCESS) {
                        store.clearVerified(context)
                    } else if (payment.status == PaymentStatus.PENDING ||
                        (payment.status == PaymentStatus.FAILED &&
                            payment.failureAcknowledgment() != context.ids.acknowledgedFailure)
                    ) {
                        val verifiedRecord = if (payment.status == PaymentStatus.PENDING &&
                            context.ids.acknowledgedFailure != null
                        ) store.clearFailureAcknowledgment(context) ?: return@withContext else context
                        store.navigateIfCurrent(verifiedRecord) {
                            if (canNavigate()) {
                                useNavigationGeneration(context.generation)
                                if (navigatedPayments.add(key)) navigate()
                            }
                        }
                    }
                    return@withContext
                }
            }
        }
    }

    // A freshly created Checkout entry holds this permission only in the running process.
    fun authorizeNewPayment(entryId: String) { freshPaymentEntry = entryId }

    fun consumeNewPaymentAuthorization(entryId: String): Boolean {
        if (freshPaymentEntry != entryId) return false
        freshPaymentEntry = null
        return true
    }

    fun observeStartupNavigation(sessionId: String?, entryId: String) {
        if (startupSession != sessionId) {
            startupSession = sessionId
            startupEntry = null
            leftStartup = false
        }
        if (startupEntry == null) startupEntry = entryId
        else if (startupEntry != entryId) leftStartup = true
    }

    fun isStartupNavigation(sessionId: String?, entryId: String): Boolean =
        startupSession == sessionId && startupEntry == entryId && !leftStartup

    private fun useNavigationGeneration(generation: SessionGeneration) {
        if (navigationGeneration == generation) return
        navigationGeneration = generation
        navigatedPayments.clear()
    }

    private sealed interface Verification {
        data class Verified(val channel: OrderChannel, val payment: Payment) : Verification
        data object Retry : Verification
        data object Rejected : Verification
    }

    private companion object {
        val RETRY_DELAYS_MS = listOf(2_000L, 8_000L, 20_000L, 60_000L)
    }
}

internal fun Payment.failureAcknowledgment(): String? =
    paymentReference.takeIf { status == PaymentStatus.FAILED }
