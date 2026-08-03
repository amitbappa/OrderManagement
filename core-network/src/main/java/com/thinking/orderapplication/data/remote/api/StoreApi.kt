package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.CategoryResponseDto
import com.thinking.orderapplication.data.remote.dto.StoreResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface StoreApi {
    @GET("api/stores")
    suspend fun getStores(@Query("channel") channel: String): Response<List<StoreResponseDto>>

    @GET("api/stores/{storeId}")
    suspend fun getStore(
        @Path("storeId") storeId: Long,
        @Query("channel") channel: String,
    ): Response<StoreResponseDto>

    @GET("api/stores/{storeId}/categories")
    suspend fun getCategories(
        @Path("storeId") storeId: Long,
        @Query("channel") channel: String,
    ): Response<List<CategoryResponseDto>>
}
