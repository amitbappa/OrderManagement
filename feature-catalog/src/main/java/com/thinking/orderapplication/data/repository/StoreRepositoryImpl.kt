package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.StoreApi
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.mapper.*
import com.thinking.orderapplication.domain.model.*
import kotlinx.coroutines.CancellationException
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.domain.common.ApiResult
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.StoreType

class StoreRepositoryImpl @Inject constructor(
    private val api: StoreApi,
    private val gson: Gson,
) : StoreRepository {
    override suspend fun getDisclosures(storeId: Long): Map<String, String> =
        when (val result = execute({ api.getDisclosures(storeId) }) { it }) {
            is ApiResult.Success -> result.data.filterKeys { it in setOf("legalName", "foodRegistration") }
            is ApiResult.Error -> emptyMap()
        }

    override suspend fun getDiscoveryMetadata(locale: String) = execute(
        { api.getDiscoveryMetadata(locale = locale) },
    ) { it.toDiscoveryDomain() }

    override suspend fun getDiscoveryPage(categoryKey: String, kind: DiscoveryResultKind, cursor: String?): ApiResult<DiscoveryPage> =
        if (kind == DiscoveryResultKind.DISHES) execute(
            { api.getDiscoveryDishes(categoryKey = categoryKey, cursor = cursor) },
        ) { body ->
            body.validateDiscovery(categoryKey, kind)
            DiscoveryPage(body.taxonomyRevision, dishes = body.items.map { it.toDiscoveryDomain(categoryKey) },
                partial = body.dataStatus == "PARTIAL", warningCodes = body.warnings.map { it.code },
                hasNext = body.page.hasNext, nextCursor = body.page.nextCursor)
        } else execute(
            { api.getDiscoveryRestaurants(categoryKey = categoryKey, cursor = cursor) },
        ) { body ->
            body.validateDiscovery(categoryKey, kind)
            DiscoveryPage(body.taxonomyRevision, restaurants = body.items.map { it.toDiscoveryDomain(categoryKey) },
                partial = body.dataStatus == "PARTIAL", warningCodes = body.warnings.map { it.code },
                hasNext = body.page.hasNext, nextCursor = body.page.nextCursor)
        }

    override suspend fun getStores(channel: OrderChannel) = execute(
        { api.getStores(channel.backendValue) },
    ) { stores ->
        stores.map { it.toDomain() }.filter { it.orderChannel == channel }
    }
    override suspend fun getStore(storeId: Long, channel: OrderChannel) = execute(
        { api.getStore(storeId, channel.backendValue) },
    ) { dto ->
        dto.toDomain().also { store ->
            if (store.type.authoritativeChannel() != channel) throw ChannelMismatchException()
        }
    }
    override suspend fun getCategories(storeId: Long, channel: OrderChannel) =
        execute({ api.getCategories(storeId, channel.backendValue) }) { categories ->
            categories.map { it.toDomain() }.also { mapped ->
                if (mapped.any { it.orderChannel != channel }) throw ChannelMismatchException()
            }
        }

    override suspend fun getChannelCategories(channel: OrderChannel) =
        execute({ api.getChannelCategories(channel.backendValue) }) { categories ->
            categories.map { it.toDomain() }.also { mapped ->
                if (mapped.any { it.orderChannel != channel }) throw ChannelMismatchException()
            }
        }

    private suspend fun <T, R> execute(
        request: suspend () -> Response<T>,
        transform: (T) -> R,
    ): ApiResult<R> = try {
        val response = request()
        val body = response.body()
        when {
            response.isSuccessful && body != null -> ApiResult.Success(transform(body))
            response.isSuccessful -> ApiResult.Error("The server returned an empty response.", response.code())
            else -> {
                val error = parseError(response)
                ApiResult.Error(error?.message?.takeIf(String::isNotBlank) ?: defaultMessage(response.code()), response.code(), error?.code)
            }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: ChannelMismatchException) {
        ApiResult.Error("Store or category not found.", 404)
    } catch (_: IOException) {
        ApiResult.Error("Unable to reach the server. Check your connection and try again.")
    } catch (_: Exception) {
        ApiResult.Error("The catalog response could not be read. Please try again.")
    }

    private fun parseError(response: Response<*>): ErrorResponseDto? = response.errorBody()?.string()
        ?.takeIf(String::isNotBlank)
        ?.let { runCatching { gson.fromJson(it, ErrorResponseDto::class.java) }.getOrNull() }

    private fun defaultMessage(code: Int) = when (code) {
        400 -> "The catalog request is invalid."
        401 -> "Please log in to continue."
        403 -> "You do not have access to this catalog."
        404 -> "Store or category not found."
        409 -> "The catalog request conflicts with current data."
        in 500..599 -> "The catalog service is temporarily unavailable."
        else -> "The server could not complete the request."
    }

    private fun StoreType.authoritativeChannel(): OrderChannel = when (this) {
        StoreType.RESTAURANT -> OrderChannel.FOOD
        StoreType.MARKET, StoreType.GROCERY, StoreType.MEAT_SHOP, StoreType.FISH_MARKET -> OrderChannel.MARKET
        StoreType.UNKNOWN -> OrderChannel.UNKNOWN
    }

    private class ChannelMismatchException : RuntimeException()
}
