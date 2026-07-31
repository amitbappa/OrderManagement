package com.thinking.orderapplication.data.remote.dto

data class UserProfileResponseDto(
    val id: Long,
    val name: String,
    val phone: String,
    val email: String,
    val role: String,
    val createdAt: String,
)
