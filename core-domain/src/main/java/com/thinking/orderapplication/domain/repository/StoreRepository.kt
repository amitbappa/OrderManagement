package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.config.OrderChannel

interface StoreRepository {
    suspend fun getStores(channel: OrderChannel): ApiResult<List<Store>>
    suspend fun getStore(storeId: Long, channel: OrderChannel): ApiResult<Store>
    suspend fun getCategories(storeId: Long, channel: OrderChannel): ApiResult<List<Category>>
}
