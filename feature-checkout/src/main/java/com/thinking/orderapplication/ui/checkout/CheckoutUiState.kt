package com.thinking.orderapplication.ui.checkout

import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.domain.model.CheckoutPreview
import com.thinking.orderapplication.domain.model.PaymentMethod

data class CheckoutUiState(
    val supplyTaxQa: Boolean = false,
    val isLoading: Boolean = true,
    val cart: Cart? = null,
    val loadError: String? = null,
    val isPlacingOrder: Boolean = false,
    val submissionError: String? = null,
    val createdOrder: Order? = null,
    val addresses: List<Address> = emptyList(),
    val selectedAddressId: Long? = null,
    val addressError: String? = null,
    val deliveryInstructions: String = "",
    val preview: CheckoutPreview? = null,
    val isPreviewLoading: Boolean = false,
    val previewError: String? = null,
    val selectedPaymentMethod: PaymentMethod = PaymentMethod.RAZORPAY,
    val couponInput: String = "",
    val activeCouponCode: String? = null,
    val couponError: String? = null,
    val storeUnavailable: Boolean = false,
    val existingOrderId: Long? = null,
    val existingPaymentMethod: PaymentMethod? = null,
    val existingOrderCanResume: Boolean = true,
)

data class CheckoutNavigationEvent(
    val orderId: Long,
    val paymentMethod: PaymentMethod,
    val newOrderCreatedInProcess: Boolean = false,
)
