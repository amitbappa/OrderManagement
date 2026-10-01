package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.WishlistApi
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.dto.WishlistResponseDto
import com.thinking.orderapplication.data.remote.dto.AddWishlistProductRequestDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.Wishlist
import com.thinking.orderapplication.domain.repository.WishlistRepository
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.common.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WishlistRepositoryImpl @Inject constructor(
    private val api: WishlistApi,
    private val gson: Gson,
    accountStateRegistry: AccountScopedStateRegistry = AccountScopedStateRegistry(),
) : WishlistRepository, AccountScopedStateCleaner {
    private val wishlists = OrderChannel.entries
        .filter { it != OrderChannel.UNKNOWN }
        .associateWith { MutableStateFlow<Wishlist?>(null) }

    init {
        accountStateRegistry.register(this)
    }

    override fun wishlist(channel: OrderChannel): StateFlow<Wishlist?> = state(channel).asStateFlow()

    override fun clearForAccountSwitch() {
        wishlists.values.forEach { it.value = null }
    }

    override suspend fun getWishlist(channel: OrderChannel): ApiResult<Wishlist> =
        execute(channel) { api.getWishlist(channel.backendValue) }

    override suspend fun addProduct(channel: OrderChannel, productId: Long, variantId: Long?): ApiResult<Wishlist> =
        execute(channel) {
            api.addProduct(
                productId,
                channel.backendValue,
                AddWishlistProductRequestDto(variantId),
            )
        }

    override suspend fun removeProduct(channel: OrderChannel, productId: Long): ApiResult<Wishlist> =
        execute(channel) { api.removeProduct(productId) }

    private suspend fun execute(
        requestedChannel: OrderChannel?,
        request: suspend () -> Response<WishlistResponseDto>,
    ): ApiResult<Wishlist> {
        return try {
            val response = request()
            val body = response.body()
            when {
                response.isSuccessful && body != null -> {
                    val mapped = body.toDomain()
                    val items = if (requestedChannel == null) mapped.items else mapped.items.filter {
                        it.orderChannel == requestedChannel
                    }
                    val wishlist = mapped.copy(items = items, totalItems = items.size)
                    if (requestedChannel != null) state(requestedChannel).value = wishlist
                    else updateKnownChannelStates(mapped)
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

    private fun state(channel: OrderChannel): MutableStateFlow<Wishlist?> =
        requireNotNull(wishlists[channel]) { "A concrete FOOD or MARKET channel is required" }

    private fun updateKnownChannelStates(wishlist: Wishlist) {
        wishlists.forEach { (channel, state) ->
            val items = wishlist.items.filter { it.orderChannel == channel }
            state.value = wishlist.copy(items = items, totalItems = items.size)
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
