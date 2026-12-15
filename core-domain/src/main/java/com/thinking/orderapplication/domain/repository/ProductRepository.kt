package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductPage
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.config.OrderChannel

interface ProductRepository {
    suspend fun verifiedDisclosures(id: Long, variantId: Long?): ApiResult<Map<String, String>> =
        ApiResult.Error("Product disclosures are unavailable.")

    suspend fun getProducts(channel: OrderChannel): ApiResult<List<Product>>
    suspend fun getProduct(id: Long, channel: OrderChannel): ApiResult<Product>
    suspend fun getStoreProducts(
        storeId: Long,
        channel: OrderChannel,
        categoryId: Long? = null,
        page: Int = 0,
        size: Int = 20,
    ): ApiResult<ProductPage>
}
