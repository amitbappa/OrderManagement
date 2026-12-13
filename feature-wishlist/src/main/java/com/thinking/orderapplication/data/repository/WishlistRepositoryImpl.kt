package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.ApiErrorParser
import com.thinking.orderapplication.data.remote.api.WishlistApi
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.remote.dto.WishlistResponseDto
import com.thinking.orderapplication.data.remote.dto.AddWishlistProductRequestDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.Wishlist
import com.thinking.orderapplication.domain.repository.WishlistRepository
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.common.ApiErrorKind
import com.thinking.orderapplication.domain.common.ApiResult
import kotlinx.coroutines.CancellationException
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
    gson: Gson,
    accountStateRegistry: AccountScopedStateRegistry = AccountScopedStateRegistry(),
) : WishlistRepository, AccountScopedStateCleaner {
    private val errors = ApiErrorParser(gson)
    private val accountLock = Any()
    private var accountVersion = 0L

    private val wishlists = OrderChannel.entries
        .filter { it != OrderChannel.UNKNOWN }
        .associateWith { MutableStateFlow<Wishlist?>(null) }

    init {
        accountStateRegistry.register(this)
    }

    override fun wishlist(channel: OrderChannel): StateFlow<Wishlist?> = state(channel).asStateFlow()

    override fun clearForAccountSwitch() = synchronized(accountLock) {
        accountVersion++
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
        requestedChannel: OrderChannel,
        request: suspend () -> Response<WishlistResponseDto>,
    ): ApiResult<Wishlist> {
        val cache = state(requestedChannel)
        val requestAccount = synchronized(accountLock) { accountVersion }
        return try {
            val response = request()
            val body = response.body()
            when {
                response.isSuccessful && body != null -> {
                    val mapped = body.toDomain()
                    val items = mapped.items.filter { it.orderChannel == requestedChannel }
                    val wishlist = mapped.copy(items = items, totalItems = items.size)
                    synchronized(accountLock) {
                        if (requestAccount == accountVersion) {
                            cache.value = wishlist
                            ApiResult.Success(wishlist)
                        } else {
                            ApiResult.Error("The account changed. Refresh your wishlist.")
                        }
                    }
                }
                response.isSuccessful -> ApiResult.Error(
                    "The server returned an empty response.",
                    response.code(),
                    kind = ApiErrorKind.UNEXPECTED,
                )
                else -> errors.featureError(
                    response,
                    "Wishlist is unavailable on this connection.",
                    ::defaultMessage,
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            ApiResult.Error("Unable to reach the server. Check your connection and try again.", kind = ApiErrorKind.NETWORK)
        } catch (_: Exception) {
            ApiResult.Error("Something went wrong. Please try again.", kind = ApiErrorKind.UNEXPECTED)
        }
    }

    private fun state(channel: OrderChannel): MutableStateFlow<Wishlist?> =
        requireNotNull(wishlists[channel]) { "A concrete FOOD or MARKET channel is required" }

    private fun defaultMessage(status: Int): String = when (status) {
        400 -> "This product cannot be added to the wishlist."
        403 -> "You do not have permission to use this wishlist."
        409 -> "This product is already in your wishlist."
        in 500..599 -> "The server could not complete the wishlist request. Try again."
        else -> "The wishlist request could not be completed."
    }
}
