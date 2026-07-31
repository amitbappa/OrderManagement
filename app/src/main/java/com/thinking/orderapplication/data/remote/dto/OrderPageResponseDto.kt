package com.thinking.orderapplication.data.remote.dto

data class OrderPageResponseDto(
    val content: List<OrderSummaryResponseDto>,
    val number: Int,
    val totalPages: Int,
    val totalElements: Long,
    val last: Boolean,
)
