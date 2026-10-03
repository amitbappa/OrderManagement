package com.thinking.orderapplication.domain.model

data class Address(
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
    val isDefault: Boolean,
    val createdAt: String?,
    val updatedAt: String?,
    val latitude: Double? = null,
    val longitude: Double? = null,
)
