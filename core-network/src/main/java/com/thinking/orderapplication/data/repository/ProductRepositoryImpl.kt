package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.ProductApi
import com.thinking.orderapplication.data.remote.api.StoreApi
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductPage
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.common.ApiResult
import retrofit2.Response
import java.io.IOException
import java.util.Currency
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import com.thinking.orderapplication.config.OrderChannel

class ProductRepositoryImpl @Inject constructor(
    private val productApi: ProductApi,
    private val gson: Gson,
    private val storeApi: StoreApi,
) : ProductRepository {
    override suspend fun verifiedDisclosures(id: Long, variantId: Long?): Map<String, String>? =
        when (val result = safeApiCall(request = { productApi.verifiedDisclosures(id, variantId) }, transform = { it })) {
            is ApiResult.Success -> result.data
            is ApiResult.Error -> null
        }

    override suspend fun getProducts(channel: OrderChannel): ApiResult<List<Product>> =
        safeApiCall(
            request = { productApi.getProducts(channel.backendValue) },
            transform = { products ->
                products.map { it.toDomain() }
                    .filter { it.orderChannel == channel }
            },
        )

    override suspend fun getProduct(id: Long, channel: OrderChannel): ApiResult<Product> {
        val result = safeApiCall(
            request = { productApi.getProduct(id, channel.backendValue) },
            transform = { dto -> dto.toDomain().requireChannel(channel) },
        )
        if (result !is ApiResult.Success) return result
        val product = result.data
        val storeId = product.storeId ?: return result
        // Full ProductResponse has no currency. Resolve its owning merchant once per detail load,
        // never for each card/list item. Failed context must not turn into a device-locale currency.
        val currency = try {
            val response = storeApi.getStore(storeId, channel.backendValue)
            response.body()?.takeIf {
                response.isSuccessful && it.id == storeId &&
                    OrderChannel.fromBackendValue(it.orderChannel) == channel
            }?.currency?.let { code ->
                runCatching { Currency.getInstance(code).currencyCode }.getOrNull()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        return ApiResult.Success(product.copy(currency = currency,
            variants = product.variants.map { it.copy(currency = currency) }))
    }

    override suspend fun getStoreProducts(
        storeId: Long,
        channel: OrderChannel,
        categoryId: Long?,
        page: Int,
        size: Int,
    ): ApiResult<ProductPage> = safeApiCall(
        request = { productApi.getStoreProducts(storeId, channel.backendValue, categoryId, page, size) },
        transform = { dto ->
            dto.toDomain().also { result ->
                if (result.products.any { it.orderChannel != channel }) {
                    throw ChannelMismatchException()
                }
            }
        },
    )

    private suspend fun <T, R> safeApiCall(
        request: suspend () -> Response<T>,
        transform: (T) -> R,
    ): ApiResult<R> {
        return try {
            val response = request()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiResult.Success(transform(body))
            } else if (response.isSuccessful) {
                ApiResult.Error("The server returned an empty response.", response.code())
            } else {
                ApiResult.Error(
                    message = parseErrorMessage(response) ?: defaultMessage(response.code()),
                    statusCode = response.code(),
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: ChannelMismatchException) {
            ApiResult.Error("Product not found.", 404)
        } catch (_: IOException) {
            ApiResult.Error("Unable to reach the server. Check your connection and try again.")
        } catch (_: Exception) {
            ApiResult.Error("Something went wrong. Please try again.")
        }
    }

    private fun parseErrorMessage(response: Response<*>): String? {
        val body = response.errorBody()?.string()?.takeIf(String::isNotBlank) ?: return null
        return runCatching {
            gson.fromJson(body, ErrorResponseDto::class.java).message?.takeIf(String::isNotBlank)
        }.getOrNull()
    }

    private fun defaultMessage(statusCode: Int): String = when (statusCode) {
        404 -> "Product not found."
        else -> "The server could not complete the request."
    }

    private fun Product.requireChannel(channel: OrderChannel): Product {
        if (orderChannel != channel) throw ChannelMismatchException()
        return this
    }

    private class ChannelMismatchException : RuntimeException()
}
