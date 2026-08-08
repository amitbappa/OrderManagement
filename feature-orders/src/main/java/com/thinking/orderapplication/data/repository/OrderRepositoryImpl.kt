package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.remote.api.OrderApi
import com.thinking.orderapplication.data.remote.dto.CheckoutRequestDto
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.common.ApiResult
import java.io.IOException
import javax.inject.Inject

class OrderRepositoryImpl @Inject constructor(
    private val orderApi: OrderApi,
    private val gson: Gson,
    private val appConfiguration: AppConfiguration,
) : OrderRepository {
    private val channel get() = appConfiguration.orderChannel.backendValue

    override suspend fun preview(addressId: Long, deliveryInstructions: String?) = execute(
        request = { orderApi.preview(channel, CheckoutRequestDto(addressId, deliveryInstructions.normalized())) },
        transform = { it.toDomain() }, defaultMessage = ::checkoutDefaultMessage,
    )

    override suspend fun checkout(addressId: Long, deliveryInstructions: String?) = execute(
        request = { orderApi.checkout(channel, CheckoutRequestDto(addressId, deliveryInstructions.normalized())) },
        transform = { dto -> dto.toDomain().requireCurrentChannel() },
        defaultMessage = ::checkoutDefaultMessage,
    )

    override suspend fun getMyOrders(page: Int, size: Int) = execute(
        request = { orderApi.getMyOrders(page, size, ORDER_SORT, channel) },
        transform = { dto ->
            dto.toDomain().also { result -> result.orders.forEach { it.requireCurrentChannel() } }
        }, defaultMessage = ::historyDefaultMessage,
    )

    override suspend fun getOrderDetails(orderId: Long) = execute(
        request = { orderApi.getOrderDetails(orderId, channel) },
        transform = { it.toDomain().requireCurrentChannel() }, defaultMessage = ::detailsDefaultMessage,
    )

    override suspend fun getOrderHistory(orderId: Long) = execute(
        request = { orderApi.getOrderHistory(orderId, channel) },
        transform = { list -> list.map { it.toDomain() } }, defaultMessage = ::detailsDefaultMessage,
    )

    override suspend fun getTracking(orderId: Long) = execute(
        request = { orderApi.getTracking(orderId, channel) },
        transform = { it.toDomain() },
        defaultMessage = { code -> if (code == 404) TRACKING_UNAVAILABLE else detailsDefaultMessage(code) },
    )

    override suspend fun cancelOrder(orderId: Long) = execute(
        request = { orderApi.cancelOrder(orderId, channel) },
        transform = { it.toDomain().requireCurrentChannel() }, defaultMessage = ::detailsDefaultMessage,
    )

    private fun String?.normalized(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun Order.requireCurrentChannel(): Order {
        if (orderChannel != OrderChannel.UNKNOWN && orderChannel != appConfiguration.orderChannel) {
            throw ChannelMismatchException()
        }
        return this
    }

    private fun OrderSummary.requireCurrentChannel() {
        if (orderChannel != OrderChannel.UNKNOWN && orderChannel != appConfiguration.orderChannel) {
            throw ChannelMismatchException()
        }
    }

    private suspend fun <Dto : Any, Domain> execute(
        request: suspend () -> retrofit2.Response<Dto>,
        transform: (Dto) -> Domain,
        defaultMessage: (Int) -> String,
    ): ApiResult<Domain> = try {
        val response = request()
        val body = response.body()
        when {
            response.isSuccessful && body != null -> ApiResult.Success(transform(body))
            response.isSuccessful -> ApiResult.Error("The server returned an empty response.", response.code())
            else -> ApiResult.Error(
                backendMessage(response.errorBody()?.string()) ?: defaultMessage(response.code()),
                response.code(),
            )
        }
    } catch (_: ChannelMismatchException) {
        ApiResult.Error("This order is not available in this application.", 404)
    } catch (_: IOException) {
        ApiResult.Error("Unable to reach the server. Check your connection and try again.")
    } catch (_: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }

    private fun backendMessage(errorBody: String?): String? = errorBody?.takeIf(String::isNotBlank)
        ?.let { runCatching { gson.fromJson(it, ErrorResponseDto::class.java).message }.getOrNull() }
        ?.takeIf(String::isNotBlank)

    private fun checkoutDefaultMessage(status: Int) = when (status) {
        400 -> "The cart is empty or cannot be checked out."
        401, 403 -> "Your session has expired. Please log in again."
        404 -> "The cart, address, or product was not found."
        409 -> "The cart changed. Review it and try again."
        else -> "The server could not complete the order."
    }

    private fun historyDefaultMessage(status: Int) = when (status) {
        401, 403 -> "Your session has expired. Please log in again."
        else -> "Your orders could not be loaded."
    }

    private fun detailsDefaultMessage(status: Int) = when (status) {
        400 -> "The order request is invalid."
        401, 403 -> "Your session has expired. Please log in again."
        404 -> "The order is not available."
        409 -> "This order operation is not allowed in its current state."
        else -> "The order could not be loaded."
    }

    private class ChannelMismatchException : RuntimeException()

    private companion object {
        const val ORDER_SORT = "createdAt,desc"
        const val TRACKING_UNAVAILABLE = "Tracking is unavailable for this order."
    }
}
