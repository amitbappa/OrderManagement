package com.thinking.orderapplication.domain.model

data class AddressInput(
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
