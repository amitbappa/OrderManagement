package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.domain.auth.SessionGeneration
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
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
    @javax.inject.Named("syntheticSupplyCheckout") private val supplyTaxQa: Boolean = false,
) : OrderRepository {
    override suspend fun preview(channel: OrderChannel, addressId: Long, deliveryInstructions: String?, couponCode: String?, paymentMethod: PaymentMethod) = execute(
        request = { orderApi.preview(channel.backendValue, CheckoutRequestDto(addressId, deliveryInstructions.normalized(), couponCode = couponCode.normalized(), paymentMethod = paymentMethod.name,
            merchandiseTaxVerification = true.takeIf { supplyTaxQa }), coroutineContext[SessionGeneration]) },
        transform = { it.toDomain() }, defaultMessage = ::checkoutDefaultMessage,
    )

    override suspend fun checkout(
        channel: OrderChannel,
        addressId: Long,
        deliveryInstructions: String?,
        expectedPayableAmount: java.math.BigDecimal?,
        paymentMethod: PaymentMethod,
        couponCode: String?,
        quoteVersion: String?,
    ) = execute(
        request = {
            orderApi.checkout(
                channel.backendValue,
                CheckoutRequestDto(
                    addressId = addressId,
                    deliveryInstructions = deliveryInstructions.normalized(),
                    expectedPayableAmount = expectedPayableAmount,
                    paymentMethod = paymentMethod.name,
                    couponCode = couponCode.normalized(),
                    quoteVersion = quoteVersion,
                    merchandiseTaxVerification = true.takeIf { supplyTaxQa },
                ),
                coroutineContext[SessionGeneration],
            )
        },
        transform = { dto -> dto.toDomain().requireChannel(channel) },
        defaultMessage = ::checkoutDefaultMessage,
    )

    override suspend fun previewMarket(scope: MarketCheckoutScope, addressId: Long, deliveryInstructions: String?,
                                       couponCode: String?, paymentMethod: PaymentMethod) = execute(
        request = {
            orderApi.previewMarket(scope.storeId, marketRequest(scope, addressId, deliveryInstructions,
                couponCode, paymentMethod), coroutineContext[SessionGeneration])
        },
        transform = { dto ->
            if (dto.store?.id != scope.storeId) throw ChannelMismatchException()
            dto.toDomain()
        },
        defaultMessage = ::checkoutDefaultMessage,
    )

    override suspend fun checkoutMarket(scope: MarketCheckoutScope, addressId: Long, deliveryInstructions: String?,
                                        expectedPayableAmount: java.math.BigDecimal, paymentMethod: PaymentMethod,
                                        couponCode: String?, quoteVersion: String) = execute(
        request = {
            val request = marketRequest(scope, addressId, deliveryInstructions, couponCode, paymentMethod)
                .copy(expectedPayableAmount = expectedPayableAmount, quoteVersion = quoteVersion)
            orderApi.checkoutMarket(scope.storeId, request, coroutineContext[SessionGeneration])
        },
        transform = { it.toDomain().requireMarketStore(scope) },
        defaultMessage = ::checkoutDefaultMessage,
    )

    override suspend fun marketCheckoutReceipt(scope: MarketCheckoutScope) = execute(
        request = { orderApi.marketCheckoutReceipt(scope.storeId, scope.cartId, coroutineContext[SessionGeneration]) },
        transform = { it.toDomain().requireMarketStore(scope) },
        defaultMessage = ::detailsDefaultMessage,
    )

    private fun marketRequest(scope: MarketCheckoutScope, addressId: Long, instructions: String?,
                              couponCode: String?, method: PaymentMethod) = CheckoutRequestDto(
        addressId = addressId,
        deliveryInstructions = instructions.normalized(),
        paymentMethod = method.name,
        couponCode = couponCode.normalized(),
        merchandiseTaxVerification = true.takeIf { method != PaymentMethod.RAZORPAY },
        cartId = scope.cartId,
    )

    private fun Order.requireMarketStore(scope: MarketCheckoutScope): Order {
        if (orderChannel != OrderChannel.MARKET || storeId != scope.storeId) throw ChannelMismatchException()
        return this
    }

    override suspend fun getMyOrders(channel: OrderChannel?, page: Int, size: Int) = execute(
        request = { orderApi.getMyOrders(page, size, ORDER_SORT, channel?.backendValue, coroutineContext[SessionGeneration]) },
        transform = { dto ->
            dto.toDomain().also { result ->
                if (channel != null) result.orders.forEach { it.requireChannel(channel) }
            }
        }, defaultMessage = ::historyDefaultMessage,
    )

    override suspend fun getOrderDetails(orderId: Long, channel: OrderChannel?) = execute(
        request = { orderApi.getOrderDetails(orderId, channel?.backendValue, coroutineContext[SessionGeneration]) },
        transform = { dto -> dto.toDomain().also { if (channel != null) it.requireChannel(channel) } },
        defaultMessage = ::detailsDefaultMessage,
    )

    override suspend fun getSupplyRefunds(orderId: Long) = execute(
        request = { orderApi.getSupplyRefunds(orderId, coroutineContext[SessionGeneration]) },
        transform = { dto -> SupplyRefundSummary(dto.confirmedByLifecycleAmount,
            dto.refunds.map { CustomerSupplyRefund(it.id, it.status, it.gross, it.currency) },
            dto.historicalRefundUnderReview) },
        defaultMessage = ::detailsDefaultMessage,
    )

    override suspend fun getOrderHistory(orderId: Long, channel: OrderChannel?) = execute(
        request = { orderApi.getOrderHistory(orderId, channel?.backendValue, coroutineContext[SessionGeneration]) },
        transform = { list -> list.map { it.toDomain() } }, defaultMessage = ::detailsDefaultMessage,
    )

    override suspend fun getTracking(orderId: Long, channel: OrderChannel?) = execute(
        request = { orderApi.getTracking(orderId, channel?.backendValue, coroutineContext[SessionGeneration]) },
        transform = { it.toDomain() },
        defaultMessage = { code -> if (code == 404) TRACKING_UNAVAILABLE else detailsDefaultMessage(code) },
    )

    override suspend fun cancelOrder(orderId: Long, channel: OrderChannel?) = execute(
        request = { orderApi.cancelOrder(orderId, channel?.backendValue, coroutineContext[SessionGeneration]) },
        transform = { dto -> dto.toDomain().also { if (channel != null) it.requireChannel(channel) } },
        defaultMessage = ::detailsDefaultMessage,
    )

    private fun String?.normalized(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun Order.requireChannel(channel: OrderChannel): Order {
        if (orderChannel != OrderChannel.UNKNOWN && orderChannel != channel) {
            throw ChannelMismatchException()
        }
        return this
    }

    private fun OrderSummary.requireChannel(channel: OrderChannel) {
        if (orderChannel != OrderChannel.UNKNOWN && orderChannel != channel) {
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
            else -> {
                val backend = backendError(response.errorBody()?.string())
                ApiResult.Error(backend?.message?.takeIf(String::isNotBlank) ?: defaultMessage(response.code()), response.code(), backend?.code)
            }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: ChannelMismatchException) {
        ApiResult.Error("This order is not available in this application.", 404)
    } catch (_: IOException) {
        ApiResult.Error("Unable to reach the server. Check your connection and try again.")
    } catch (_: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }

    private fun backendError(errorBody: String?): ErrorResponseDto? = errorBody?.takeIf(String::isNotBlank)
        ?.let { runCatching { gson.fromJson(it, ErrorResponseDto::class.java) }.getOrNull() }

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
