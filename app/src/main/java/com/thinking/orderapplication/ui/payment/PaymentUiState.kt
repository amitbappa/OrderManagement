package com.thinking.orderapplication.ui.payment

import com.thinking.orderapplication.domain.model.*

data class PaymentUiState(
    val isLoading: Boolean = true,
    val isInitializing: Boolean = false,
    val isProcessing: Boolean = false,
    val isRefreshing: Boolean = false,
    val payment: Payment? = null,
    val selectedScenario: SandboxPaymentScenario = SandboxPaymentScenario.SANDBOX_SUCCESS,
    val errorMessage: String? = null,
    val orderConfirmed: Boolean = false,
)
