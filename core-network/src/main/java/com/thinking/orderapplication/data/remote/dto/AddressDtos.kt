package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class AddressRequestDto(
    val fullName: String,
    val phone: String,
    val addressLine1: String,
    val addressLine2: String?,
    val city: String,
    val state: String,
    val postalCode: String,
    val country: String,
    val type: String,
    val defaultAddress: Boolean,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

data class AddressResponseDto(
    val id: Long,
    val fullName: String,
    val phone: String,
    val addressLine1: String,
    val addressLine2: String?,
    val city: String,
    val state: String,
    val postalCode: String,
    val country: String,
    val type: String,
    val defaultAddress: Boolean,
    val createdAt: String?,
    val updatedAt: String?,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

data class CheckoutRequestDto(
    val addressId: Long,
    val deliveryInstructions: String? = null,
    val expectedPayableAmount: BigDecimal? = null,
    val paymentMethod: String? = null,
    val couponCode: String? = null,
    val quoteVersion: String? = null,
    val merchandiseTaxVerification: Boolean? = null,
    val cartId: Long? = null,
)
