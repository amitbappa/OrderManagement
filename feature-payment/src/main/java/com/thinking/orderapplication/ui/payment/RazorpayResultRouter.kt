package com.thinking.orderapplication.ui.payment

import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface RazorpayProviderResult {
    val generation: SessionGeneration
    val providerOrderId: String?
    val eventId: String

    data class Success(
        override val generation: SessionGeneration,
        override val eventId: String = UUID.randomUUID().toString(),
        val paymentId: String,
        override val providerOrderId: String,
        val signature: String,
    ) : RazorpayProviderResult

    data class Failure(
        override val generation: SessionGeneration,
        override val eventId: String = UUID.randomUUID().toString(),
        val code: Int,
        val message: String,
        override val providerOrderId: String? = null,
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

    fun success(generation: SessionGeneration, paymentId: String, providerOrderId: String, signature: String) {
        mutableResult.value = RazorpayProviderResult.Success(
            generation = generation,
            paymentId = paymentId,
            providerOrderId = providerOrderId,
            signature = signature,
        )
    }

    fun failure(generation: SessionGeneration, code: Int, message: String, providerOrderId: String? = null) {
        mutableResult.value = RazorpayProviderResult.Failure(
            generation = generation,
            code = code,
            message = message,
            providerOrderId = providerOrderId,
        )
    }

    fun consume(result: RazorpayProviderResult): Boolean = mutableResult.compareAndSet(result, null)

    override fun clearForAccountSwitch() {
        mutableResult.value = null
    }
}
