package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.remote.api.CartApi
import com.thinking.orderapplication.data.remote.dto.AddToCartRequestDto
import com.thinking.orderapplication.data.remote.dto.CartResponseDto
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CartRepositoryImpl @Inject constructor(
    private val cartApi: CartApi,
    private val gson: Gson,
    accountStateRegistry: AccountScopedStateRegistry = AccountScopedStateRegistry(),
) : CartRepository, AccountScopedStateCleaner {
    private val carts = OrderChannel.entries
        .filter { it != OrderChannel.UNKNOWN }
        .associateWith { MutableStateFlow<Cart?>(null) }
    private val mutableTotalItemCount = MutableStateFlow(0)
    override val totalItemCount: StateFlow<Int> = mutableTotalItemCount.asStateFlow()

    init {
        accountStateRegistry.register(this)
    }

    override fun cart(channel: OrderChannel): StateFlow<Cart?> = state(channel).asStateFlow()

    override fun clearForAccountSwitch() {
        carts.values.forEach { it.value = null }
        mutableTotalItemCount.value = 0
    }

    override suspend fun getCart(channel: OrderChannel): ApiResult<Cart> =
        execute { cartApi.getCart(channel.backendValue) }
            .also { updateCached(channel, it) }

    override suspend fun addToCart(channel: OrderChannel, productId: Long, quantity: Int, variantId: Long?): ApiResult<Cart> =
        execute {
            cartApi.addToCart(
                channel.backendValue,
                AddToCartRequestDto(
                    productId = productId,
                    quantity = quantity,
                    variantId = variantId,
                    selectedOptionIds = if (variantId == null) null else emptyList(),
                ),
            )
        }.also { updateCached(channel, it) }

    override suspend fun updateQuantity(channel: OrderChannel, cartItemId: Long, quantity: Int): ApiResult<Cart> =
        execute {
            cartApi.updateQuantity(cartItemId, quantity, channel.backendValue)
        }.also { updateCached(channel, it) }

    override suspend fun removeItem(channel: OrderChannel, cartItemId: Long): ApiResult<Cart> =
        execute {
            cartApi.removeItem(cartItemId, channel.backendValue)
        }.also { updateCached(channel, it) }

    override suspend fun clearCart(channel: OrderChannel): ApiResult<Cart> = try {
        val response = cartApi.clearCart(channel.backendValue)
        if (response.isSuccessful) {
            getCart(channel)
        } else {
            ApiResult.Error(
                parseError(response) ?: defaultMessage(response.code()),
                response.code(),
            )
        }
    } catch (_: IOException) {
        ApiResult.Error("Unable to reach the server. Check your connection and try again.")
    } catch (_: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }

    private fun updateCached(channel: OrderChannel, result: ApiResult<Cart>) {
        if (result is ApiResult.Success) {
            state(channel).value = result.data
            mutableTotalItemCount.value = carts.values.sumOf { flow ->
                flow.value?.items.orEmpty().sumOf { item -> item.quantity }
            }
        }
    }

    private fun state(channel: OrderChannel): MutableStateFlow<Cart?> =
        requireNotNull(carts[channel]) { "A concrete FOOD or MARKET channel is required" }

    private suspend fun execute(
        request: suspend () -> Response<CartResponseDto>,
    ): ApiResult<Cart> {
        return try {
            val response = request()
            val body = response.body()
            when {
                response.isSuccessful && body != null -> ApiResult.Success(body.toDomain())
                response.isSuccessful -> ApiResult.Error(
                    "The server returned an empty response.",
                    response.code(),
                )
                else -> ApiResult.Error(
                    parseError(response) ?: defaultMessage(response.code()),
                    response.code(),
                )
            }
        } catch (_: IOException) {
            ApiResult.Error("Unable to reach the server. Check your connection and try again.")
        } catch (_: Exception) {
            ApiResult.Error("Something went wrong. Please try again.")
        }
    }

    private fun parseError(response: Response<*>): String? {
        val body = response.errorBody()?.string()?.takeIf(String::isNotBlank) ?: return null
        return runCatching {
            gson.fromJson(body, ErrorResponseDto::class.java).message?.takeIf(String::isNotBlank)
        }.getOrNull()
    }

    private fun defaultMessage(status: Int): String = when (status) {
        400 -> "The cart operation is invalid."
        401, 403 -> "Your session has expired. Please log in again."
        404 -> "The cart item or product was not found."
        409 -> "This item conflicts with the current cart. Review your cart before trying again."
        else -> "The server could not complete the request."
    }
}
