package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.WishlistApi
import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.dto.WishlistResponseDto
import com.thinking.orderapplication.data.remote.dto.AddWishlistProductRequestDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.Wishlist
import com.thinking.orderapplication.domain.repository.WishlistRepository
import com.thinking.orderapplication.domain.common.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

class WishlistRepositoryImpl @Inject constructor(
    private val api: WishlistApi,
    private val gson: Gson,
    private val appConfiguration: AppConfiguration,
) : WishlistRepository {
    private val _wishlist = MutableStateFlow<Wishlist?>(null)
    override val wishlist: StateFlow<Wishlist?> = _wishlist.asStateFlow()

    override suspend fun getWishlist(): ApiResult<Wishlist> =
        execute { api.getWishlist(appConfiguration.orderChannel.backendValue) }

    override suspend fun addProduct(productId: Long, variantId: Long?): ApiResult<Wishlist> =
        execute {
            api.addProduct(
                productId,
                appConfiguration.orderChannel.backendValue,
                AddWishlistProductRequestDto(variantId),
            )
        }

    override suspend fun removeProduct(productId: Long): ApiResult<Wishlist> =
        execute { api.removeProduct(productId) }

    private suspend fun execute(
        request: suspend () -> Response<WishlistResponseDto>,
    ): ApiResult<Wishlist> {
        return try {
            val response = request()
            val body = response.body()
            when {
                response.isSuccessful && body != null -> {
                    val mapped = body.toDomain()
                    val items = mapped.items.filter {
                        it.orderChannel == appConfiguration.orderChannel
                    }
                    val wishlist = mapped.copy(items = items, totalItems = items.size)
                    _wishlist.value = wishlist
                    ApiResult.Success(wishlist)
                }
                response.isSuccessful -> ApiResult.Error(
                    "The server returned an empty response.",
                    response.code(),
                )
                else -> ApiResult.Error(
                    parseMessage(response) ?: defaultMessage(response.code()),
                    response.code(),
                )
            }
        } catch (_: IOException) {
            ApiResult.Error("Unable to reach the server. Check your connection and try again.")
        } catch (_: Exception) {
            ApiResult.Error("Something went wrong. Please try again.")
        }
    }

    private fun parseMessage(response: Response<*>): String? =
        response.errorBody()
            ?.string()
            ?.takeIf(String::isNotBlank)
            ?.let {
                runCatching {
                    gson.fromJson(it, ErrorResponseDto::class.java).message
                }.getOrNull()
            }
            ?.takeIf(String::isNotBlank)

    private fun defaultMessage(status: Int): String = when (status) {
        400 -> "This product cannot be added to the wishlist."
        401, 403 -> "Your session has expired. Please log in again."
        404 -> "The product or wishlist item was not found."
        409 -> "This product is already in your wishlist."
        else -> "The wishlist request could not be completed."
    }
}
