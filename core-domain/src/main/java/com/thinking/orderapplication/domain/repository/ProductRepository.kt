package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductPage
import com.thinking.orderapplication.domain.common.ApiResult

interface ProductRepository {
    suspend fun getProducts(): ApiResult<List<Product>>
    suspend fun getProduct(id: Long): ApiResult<Product>
    suspend fun getStoreProducts(
        storeId: Long,
        categoryId: Long? = null,
        page: Int = 0,
        size: Int = 20,
    ): ApiResult<ProductPage>
}
