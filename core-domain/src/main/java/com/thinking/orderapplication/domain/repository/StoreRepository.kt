package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.DiscoveryMetadata
import com.thinking.orderapplication.domain.model.DiscoveryPage
import com.thinking.orderapplication.domain.model.DiscoveryResultKind
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.config.OrderChannel

interface StoreRepository {
    suspend fun getDisclosures(storeId: Long): Map<String, String> = emptyMap()

    suspend fun getDiscoveryMetadata(locale: String): ApiResult<DiscoveryMetadata>
    suspend fun getDiscoveryPage(categoryKey: String,
        kind: DiscoveryResultKind,
        cursor: String? = null): ApiResult<DiscoveryPage>

    suspend fun getStores(channel: OrderChannel): ApiResult<List<Store>>
    suspend fun getStore(storeId: Long, channel: OrderChannel): ApiResult<Store>
    suspend fun getCategories(storeId: Long, channel: OrderChannel): ApiResult<List<Category>>
    /** Active merchant-owned menu sections across a channel; not a global cuisine taxonomy. */
    suspend fun getChannelCategories(channel: OrderChannel): ApiResult<List<Category>>
}
