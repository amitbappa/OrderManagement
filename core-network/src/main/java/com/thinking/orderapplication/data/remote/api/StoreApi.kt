package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.CategoryResponseDto
import com.thinking.orderapplication.data.remote.dto.StoreResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface StoreApi {
    @GET("api/marketplace/stores/{storeId}/disclosures")
    suspend fun getDisclosures(@Path("storeId") storeId: Long): Response<Map<String, String>>

    @GET("api/discovery/categories")
    suspend fun getDiscoveryMetadata(@Query("channel") channel: String = "FOOD",
        @Query("locale") locale: String): Response<com.thinking.orderapplication.data.remote.dto.DiscoveryMetadataDto>

    @GET("api/discovery/dishes")
    suspend fun getDiscoveryDishes(@Query("channel") channel: String = "FOOD",
        @Query("categoryKey") categoryKey: String, @Query("cursor") cursor: String?,
        @Query("limit") limit: Int = 20, @Query("sort") sort: String = "ID_DESC",
        @Query("itemAvailability") availability: String = "ANY"):
        Response<com.thinking.orderapplication.data.remote.dto.DiscoveryResultsDto<com.thinking.orderapplication.data.remote.dto.DiscoveryDishDto>>

    @GET("api/discovery/restaurants")
    suspend fun getDiscoveryRestaurants(@Query("channel") channel: String = "FOOD",
        @Query("categoryKey") categoryKey: String, @Query("cursor") cursor: String?,
        @Query("limit") limit: Int = 20, @Query("sort") sort: String = "ID_DESC"):
        Response<com.thinking.orderapplication.data.remote.dto.DiscoveryResultsDto<com.thinking.orderapplication.data.remote.dto.DiscoveryRestaurantDto>>

    @GET("api/categories")
    suspend fun getChannelCategories(@Query("channel") channel: String): Response<List<CategoryResponseDto>>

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
