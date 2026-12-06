package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.ProductResponseDto
import com.thinking.orderapplication.data.remote.dto.ProductPageResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ProductApi {
    @GET("api/marketplace/products/{id}/disclosures")
    suspend fun verifiedDisclosures(@Path("id") id: Long, @Query("variantId") variantId: Long?): Response<Map<String, String>>

    @GET("api/products")
    suspend fun getProducts(@Query("channel") channel: String): Response<List<ProductResponseDto>>

    @GET("api/products/{id}")
    suspend fun getProduct(
        @Path("id") id: Long,
        @Query("channel") channel: String,
    ): Response<ProductResponseDto>

    @GET("api/stores/{storeId}/products")
    suspend fun getStoreProducts(
        @Path("storeId") storeId: Long,
        @Query("channel") channel: String,
        @Query("categoryId") categoryId: Long? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
    ): Response<ProductPageResponseDto>
}
