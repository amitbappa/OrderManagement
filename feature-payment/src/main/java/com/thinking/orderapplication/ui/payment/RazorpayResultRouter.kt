package com.thinking.orderapplication.ui.payment

import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface RazorpayProviderResult {
    val eventId: String

    data class Success(
        override val eventId: String = UUID.randomUUID().toString(),
        val paymentId: String,
        val providerOrderId: String,
        val signature: String,
    ) : RazorpayProviderResult

    data class Failure(
        override val eventId: String = UUID.randomUUID().toString(),
        val code: Int,
        val message: String,
        val providerOrderId: String? = null,
    ) : RazorpayProviderResult
}

/**
 * Process-local handoff from the Razorpay Activity callback to the restored Payment ViewModel.
 * A StateFlow deliberately retains an unconsumed result across Activity recreation.
 */
@Singleton
class RazorpayResultRouter @Inject constructor(
    accountStateRegistry: AccountScopedStateRegistry,
) : AccountScopedStateCleaner {
    private val mutableResult = MutableStateFlow<RazorpayProviderResult?>(null)
    val result: StateFlow<RazorpayProviderResult?> = mutableResult.asStateFlow()

    init {
        accountStateRegistry.register(this)
    }

    fun success(paymentId: String, providerOrderId: String, signature: String) {
        mutableResult.value = RazorpayProviderResult.Success(
            paymentId = paymentId,
            providerOrderId = providerOrderId,
            signature = signature,
        )
    }

    fun failure(code: Int, message: String, providerOrderId: String? = null) {
        mutableResult.value = RazorpayProviderResult.Failure(
            code = code,
            message = message,
            providerOrderId = providerOrderId,
        )
    }

    fun consume(result: RazorpayProviderResult) {
        mutableResult.compareAndSet(result, null)
    }

    override fun clearForAccountSwitch() {
        mutableResult.value = null
    }
}
