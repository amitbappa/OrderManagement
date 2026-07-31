package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.OrderApi
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderPage
import com.thinking.orderapplication.data.remote.dto.CheckoutRequestDto
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.ui.common.ApiResult
import java.io.IOException
import javax.inject.Inject

class OrderRepositoryImpl @Inject constructor(
    private val orderApi: OrderApi,
    private val gson: Gson,
) : OrderRepository {
    override suspend fun checkout(addressId: Long): ApiResult<Order> {
        return execute(
            request = { orderApi.checkout(CheckoutRequestDto(addressId)) },
            transform = { it.toDomain() },
            defaultMessage = ::checkoutDefaultMessage,
        )
    }

    override suspend fun getMyOrders(page: Int, size: Int): ApiResult<OrderPage> {
        return execute(
            request = {
                orderApi.getMyOrders(
                    page = page,
                    size = size,
                    sort = ORDER_SORT,
                )
            },
            transform = { it.toDomain() },
            defaultMessage = ::historyDefaultMessage,
        )
    }

    override suspend fun getOrderDetails(orderId: Long): ApiResult<Order> {
        return execute(
            request = { orderApi.getOrderDetails(orderId) },
            transform = { it.toDomain() },
            defaultMessage = ::detailsDefaultMessage,
        )
    }

    private suspend fun <Dto : Any, Domain> execute(
        request: suspend () -> retrofit2.Response<Dto>,
        transform: (Dto) -> Domain,
        defaultMessage: (Int) -> String,
    ): ApiResult<Domain> {
        return try {
            val response = request()
            val body = response.body()
            when {
                response.isSuccessful && body != null -> ApiResult.Success(transform(body))
                response.isSuccessful -> ApiResult.Error(
                    "The server returned an empty response.",
                    response.code(),
                )
                else -> ApiResult.Error(
                    backendMessage(response.errorBody()?.string())
                        ?: defaultMessage(response.code()),
                    response.code(),
                )
            }
        } catch (_: IOException) {
            ApiResult.Error("Unable to reach the server. Check your connection and try again.")
        } catch (_: Exception) {
            ApiResult.Error("Something went wrong. Please try again.")
        }
    }

    private fun backendMessage(errorBody: String?): String? =
        errorBody
            ?.takeIf(String::isNotBlank)
            ?.let {
                runCatching {
                    gson.fromJson(it, ErrorResponseDto::class.java).message
                }.getOrNull()
            }
            ?.takeIf(String::isNotBlank)

    private fun checkoutDefaultMessage(status: Int): String = when (status) {
        400 -> "The cart is empty or cannot be checked out."
        401, 403 -> "Your session has expired. Please log in again."
        404 -> "The cart or a product was not found."
        409 -> "Product stock changed. Review your cart and try again."
        else -> "The server could not complete the order."
    }

    private fun historyDefaultMessage(status: Int): String = when (status) {
        401, 403 -> "Your session has expired. Please log in again."
        else -> "Your orders could not be loaded."
    }

    private fun detailsDefaultMessage(status: Int): String = when (status) {
        400 -> "The order ID is invalid."
        401 -> "Your session has expired. Please log in again."
        403 -> "You do not have permission to view this order."
        404 -> "The order was not found."
        else -> "The order could not be loaded."
    }

    private companion object {
        const val ORDER_SORT = "createdAt,desc"
    }
}
