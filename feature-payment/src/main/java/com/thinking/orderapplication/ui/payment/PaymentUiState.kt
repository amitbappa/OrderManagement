package com.thinking.orderapplication.ui.payment

import com.thinking.orderapplication.domain.model.*

data class PaymentUiState(
    val isLoading: Boolean = true,
    val isInitializing: Boolean = false,
    val isProcessing: Boolean = false,
    val isRefreshing: Boolean = false,
    val payment: Payment? = null,
    val selectedScenario: SandboxPaymentScenario? = null,
    val errorMessage: String? = null,
    val orderConfirmed: Boolean = false,
    val razorpayCheckout: RazorpayCheckout? = null,
    val isVerifying: Boolean = false,
    val checkoutExitMessage: String? = null,
    val existingPaymentRequired: Boolean = false,
)
