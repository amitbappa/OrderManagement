package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.common.ApiResult

interface StoreRepository {
    suspend fun getStores(): ApiResult<List<Store>>
    suspend fun getStore(storeId: Long): ApiResult<Store>
    suspend fun getCategories(storeId: Long): ApiResult<List<Category>>
}
