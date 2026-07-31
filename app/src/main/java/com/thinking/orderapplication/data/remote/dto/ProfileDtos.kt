package com.thinking.orderapplication.data.remote.dto

data class ProfileResponseDto(
    val id: Long,
    val name: String,
    val email: String,
    val phone: String,
    val role: String,
    val createdAt: String?,
    val updatedAt: String?,
)

data class UpdateProfileRequestDto(
    val name: String,
    val email: String,
    val phone: String,
)
