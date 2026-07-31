package com.thinking.orderapplication.domain.model

data class UserProfile(
    val id: Long,
    val name: String,
    val email: String,
    val phone: String,
    val role: String,
    val createdAt: String?,
    val updatedAt: String?,
)
