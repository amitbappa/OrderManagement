package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.ProductResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface ProductApi {
    @GET("api/products")
    suspend fun getProducts(): Response<List<ProductResponseDto>>

    @GET("api/products/{id}")
    suspend fun getProduct(
        @Path("id") id: Long,
    ): Response<ProductResponseDto>
}
