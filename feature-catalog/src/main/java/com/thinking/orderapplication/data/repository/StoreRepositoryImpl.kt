package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.StoreApi
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.repository.StoreRepository
import com.thinking.orderapplication.domain.common.ApiResult
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.config.LegacyMarketAppConfiguration
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.StoreType

class StoreRepositoryImpl @Inject constructor(
    private val api: StoreApi,
    private val gson: Gson,
    private val appConfiguration: AppConfiguration = LegacyMarketAppConfiguration,
) : StoreRepository {
    override suspend fun getStores() = execute(
        { api.getStores(appConfiguration.orderChannel.backendValue) },
    ) { stores ->
        stores.map { it.toDomain() }.filter { it.orderChannel == appConfiguration.orderChannel }
    }
    override suspend fun getStore(storeId: Long) = execute(
        { api.getStore(storeId, appConfiguration.orderChannel.backendValue) },
    ) { dto ->
        dto.toDomain().also { store ->
            if (store.type.authoritativeChannel() != appConfiguration.orderChannel) throw ChannelMismatchException()
        }
    }
    override suspend fun getCategories(storeId: Long) =
        execute({ api.getCategories(storeId, appConfiguration.orderChannel.backendValue) }) { categories ->
            categories.map { it.toDomain() }.also { mapped ->
                if (mapped.any { it.orderChannel != appConfiguration.orderChannel }) throw ChannelMismatchException()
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
            else -> ApiResult.Error(parseError(response) ?: defaultMessage(response.code()), response.code())
        }
    } catch (_: ChannelMismatchException) {
        ApiResult.Error("Store or category not found.", 404)
    } catch (_: IOException) {
        ApiResult.Error("Unable to reach the server. Check your connection and try again.")
    } catch (_: Exception) {
        ApiResult.Error("The catalog response could not be read. Please try again.")
    }

    private fun parseError(response: Response<*>): String? = response.errorBody()?.string()
        ?.takeIf(String::isNotBlank)
        ?.let { runCatching { gson.fromJson(it, ErrorResponseDto::class.java).message }.getOrNull() }
        ?.takeIf(String::isNotBlank)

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
