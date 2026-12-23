package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.remote.api.CartApi
import com.thinking.orderapplication.data.remote.dto.AddToCartRequestDto
import com.thinking.orderapplication.data.remote.dto.CartResponseDto
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.dto.MarketBasketResponseDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class CartRepositoryImpl @Inject constructor(
    private val cartApi: CartApi,
    private val gson: Gson,
    accountStateRegistry: AccountScopedStateRegistry,
    private val accountSession: AccountSession,
    @param:Named("marketBasketEndpoint") private val marketBasketEndpoint: Boolean = false,
) : CartRepository, AccountScopedStateCleaner {
    private val marketRequests = Mutex()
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
        forCartSession(channel, market = cartApi::getMarketBasket) { generation ->
            execute { cartApi.getCart(channel.backendValue, generation) }
        }

    override suspend fun addToCart(channel: OrderChannel, productId: Long, quantity: Int, variantId: Long?): ApiResult<Cart> {
        val request = AddToCartRequestDto(productId, quantity, variantId = variantId,
            selectedOptionIds = if (variantId == null) null else emptyList())
        return forCartSession(channel, market = { cartApi.addMarketItem(request, it) }, reconcileAdd = true) { generation ->
            execute { cartApi.addToCart(channel.backendValue, request, generation) }
        }
    }

    override suspend fun updateQuantity(channel: OrderChannel, cartItemId: Long, quantity: Int): ApiResult<Cart> =
        forCartSession(channel, market = { cartApi.updateMarketItem(cartItemId, quantity, it) }) { generation ->
            execute { cartApi.updateQuantity(cartItemId, quantity, channel.backendValue, generation) }
        }

    override suspend fun removeItem(channel: OrderChannel, cartItemId: Long): ApiResult<Cart> =
        forCartSession(channel, market = { cartApi.removeMarketItem(cartItemId, it) }) { generation ->
            execute { cartApi.removeItem(cartItemId, channel.backendValue, generation) }
        }

    override suspend fun clearCart(channel: OrderChannel): ApiResult<Cart> =
        forCartSession(channel, market = cartApi::clearMarketBasket) { generation ->
            safely {
                val response = cartApi.clearCart(channel.backendValue, generation)
                if (response.isSuccessful) execute { cartApi.getCart(channel.backendValue, generation) }
                else response.toCartError()
            }
        }

    private suspend fun forCartSession(
        channel: OrderChannel,
        market: suspend (SessionGeneration) -> Response<MarketBasketResponseDto>,
        reconcileAdd: Boolean = false,
        request: suspend (SessionGeneration) -> ApiResult<Cart>,
    ): ApiResult<Cart> {
        val generation = coroutineContext[SessionGeneration] ?: accountSession.currentGeneration()
            ?: return ApiResult.Error("Please sign in to access your cart.", 401)
        if (channel == OrderChannel.MARKET && marketBasketEndpoint) {
            return marketRequests.withLock {
                if (!accountSession.publishIfCurrent(generation) {}) return@withLock accountChanged()
                val result = executeMarket { market(generation) }
                if (reconcileAdd && result is ApiResult.Error &&
                    result.statusCode?.let { it >= 500 } != false
                ) {
                    publish(channel, generation, executeMarket { cartApi.getMarketBasket(generation) })
                }
                publish(channel, generation, result)
            }
        }
        return publish(channel, generation, request(generation))
    }

    private suspend fun publish(
        channel: OrderChannel,
        generation: SessionGeneration,
        result: ApiResult<Cart>,
    ): ApiResult<Cart> {
        if (result !is ApiResult.Success) return result
        val published = accountSession.publishIfCurrent(generation) {
            state(channel).value = result.data
            mutableTotalItemCount.value = carts.values.sumOf { flow ->
                flow.value?.items.orEmpty().sumOf { item -> item.quantity }
            }
        }
        return if (published) result else accountChanged()
    }

    private fun accountChanged() = ApiResult.Error("The account changed. Refresh your cart.")

    private fun state(channel: OrderChannel): MutableStateFlow<Cart?> =
        requireNotNull(carts[channel]) { "A concrete FOOD or MARKET channel is required" }

    private suspend fun execute(
        request: suspend () -> Response<CartResponseDto>,
    ): ApiResult<Cart> = safely {
        val response = request()
        val body = response.body()
        when {
            response.isSuccessful && body != null -> ApiResult.Success(body.toDomain())
            response.isSuccessful -> ApiResult.Error(
                "The server returned an empty response.",
                response.code(),
            )
            else -> response.toCartError()
        }
    }

    private suspend fun executeMarket(request: suspend () -> Response<MarketBasketResponseDto>): ApiResult<Cart> = safely {
        val response = request()
        val body = response.body()
        when {
            response.isSuccessful && body != null -> ApiResult.Success(body.toDomain())
            response.isSuccessful -> ApiResult.Error("The server returned an empty MARKET basket.", response.code())
            else -> response.toCartError()
        }
    }

    private suspend fun safely(block: suspend () -> ApiResult<Cart>): ApiResult<Cart> =
        try {
            block()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            ApiResult.Error("Unable to reach the server. Check your connection and try again.")
        } catch (_: Exception) {
            ApiResult.Error("Something went wrong. Please try again.")
        }

    private fun Response<*>.toCartError() = ApiResult.Error(
        parseError(this) ?: defaultMessage(code()),
        code(),
    )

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
