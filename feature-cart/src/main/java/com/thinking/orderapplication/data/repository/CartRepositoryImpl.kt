package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.data.remote.api.CartApi
import com.thinking.orderapplication.data.remote.dto.AddToCartRequestDto
import com.thinking.orderapplication.data.remote.dto.CartResponseDto
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.common.ApiResult
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

class CartRepositoryImpl @Inject constructor(
    private val cartApi: CartApi,
    private val gson: Gson,
    private val appConfiguration: AppConfiguration,
) : CartRepository {
    private val channel get() = appConfiguration.orderChannel.backendValue
    suspend fun addToCart(productId: Long, quantity: Int): ApiResult<Cart> =
        addToCart(productId, quantity, null)

    override suspend fun getCart(): ApiResult<Cart> =
        execute { cartApi.getCart(channel) }

    override suspend fun addToCart(productId: Long, quantity: Int, variantId: Long?): ApiResult<Cart> =
        execute {
            cartApi.addToCart(
                channel,
                AddToCartRequestDto(
                    productId = productId,
                    quantity = quantity,
                    variantId = variantId,
                    selectedOptionIds = if (variantId == null) null else emptyList(),
                ),
            )
        }

    override suspend fun updateQuantity(cartItemId: Long, quantity: Int): ApiResult<Cart> =
        execute {
            cartApi.updateQuantity(cartItemId, quantity, channel)
        }

    override suspend fun removeItem(cartItemId: Long): ApiResult<Cart> =
        execute {
            cartApi.removeItem(cartItemId, channel)
        }

    override suspend fun clearCart(): ApiResult<Cart> = try {
        val response = cartApi.clearCart(channel)
        if (response.isSuccessful) {
            getCart()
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
