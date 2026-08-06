package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.ProductApi
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductPage
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.common.ApiResult
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import com.thinking.orderapplication.config.AppConfiguration
import com.thinking.orderapplication.config.LegacyMarketAppConfiguration

class ProductRepositoryImpl @Inject constructor(
    private val productApi: ProductApi,
    private val gson: Gson,
    private val appConfiguration: AppConfiguration = LegacyMarketAppConfiguration,
) : ProductRepository {
    override suspend fun getProducts(): ApiResult<List<Product>> =
        safeApiCall(
            request = { productApi.getProducts(appConfiguration.orderChannel.backendValue) },
            transform = { products ->
                products.map { it.toDomain() }
                    .filter { it.orderChannel == appConfiguration.orderChannel }
            },
        )

    override suspend fun getProduct(id: Long): ApiResult<Product> =
        safeApiCall(
            request = { productApi.getProduct(id, appConfiguration.orderChannel.backendValue) },
            transform = { dto -> dto.toDomain().requireCurrentChannel() },
        )

    override suspend fun getStoreProducts(
        storeId: Long,
        categoryId: Long?,
        page: Int,
        size: Int,
    ): ApiResult<ProductPage> = safeApiCall(
        request = { productApi.getStoreProducts(storeId, appConfiguration.orderChannel.backendValue, categoryId, page, size) },
        transform = { dto ->
            dto.toDomain().also { result ->
                if (result.products.any { it.orderChannel != appConfiguration.orderChannel }) {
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

    private fun Product.requireCurrentChannel(): Product {
        if (orderChannel != appConfiguration.orderChannel) throw ChannelMismatchException()
        return this
    }

    private class ChannelMismatchException : RuntimeException()
}
