package com.thinking.orderapplication.data.remote.dto

data class RegisterRequestDto(
    val name: String,
    val phone: String,
    val email: String,
    val password: String,
)
