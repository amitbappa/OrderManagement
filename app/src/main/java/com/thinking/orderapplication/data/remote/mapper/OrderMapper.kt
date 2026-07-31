package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.OrderItemResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderDetailsResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderPageResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderResponseDto
import com.thinking.orderapplication.data.remote.dto.OrderSummaryResponseDto
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderItem
import com.thinking.orderapplication.domain.model.OrderPage
import com.thinking.orderapplication.domain.model.OrderSummary

fun OrderResponseDto.toDomain(): Order = Order(
    id = id,
    orderNumber = orderNumber,
    status = status,
    totalAmount = totalAmount,
    createdAt = createdAt,
    items = items.map(OrderItemResponseDto::toDomain),
)

private fun OrderItemResponseDto.toDomain(): OrderItem = OrderItem(
    productName = productName,
    quantity = quantity,
    price = price,
)

fun OrderDetailsResponseDto.toDomain(): Order = Order(
    id = id,
    orderNumber = orderNumber,
    status = status,
    totalAmount = totalAmount,
    createdAt = createdAt,
    items = items.map(OrderItemResponseDto::toDomain),
)

fun OrderSummaryResponseDto.toDomain(): OrderSummary = OrderSummary(
    id = id,
    orderNumber = orderNumber,
    status = status,
    totalAmount = totalAmount,
    createdAt = createdAt,
)

fun OrderPageResponseDto.toDomain(): OrderPage = OrderPage(
    orders = content.map(OrderSummaryResponseDto::toDomain),
    page = number,
    totalPages = totalPages,
    totalElements = totalElements,
    isLast = last,
)
