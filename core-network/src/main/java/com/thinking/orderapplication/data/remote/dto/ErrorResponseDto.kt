package com.thinking.orderapplication.data.remote.dto

data class ErrorResponseDto(
    val message: String?,
    val status: Int?,
    val timestamp: String?,
    val code: String? = null,
)
