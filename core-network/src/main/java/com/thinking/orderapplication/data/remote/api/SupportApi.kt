package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.CreateSupportIssueRequestDto
import com.thinking.orderapplication.data.remote.dto.SupportIssueDto
import com.thinking.orderapplication.data.remote.dto.SupportIssuePageDto
import com.thinking.orderapplication.domain.auth.SessionGeneration
import retrofit2.Response
import retrofit2.http.*

interface SupportApi {
    @GET("api/orders/{orderId}/issues") suspend fun forOrder(@Path("orderId") orderId: Long, @Tag generation: SessionGeneration? = null): Response<List<SupportIssueDto>>
    @GET("api/issues/{id}") suspend fun get(@Path("id") id: Long, @Tag generation: SessionGeneration? = null): Response<SupportIssueDto>
    @GET("api/issues") suspend fun mine(
        @Query("page") page: Int,
        @Query("size") size: Int,
        @Query("sort") sort: String = "createdAt,desc",
        @Tag generation: SessionGeneration? = null,
    ): Response<SupportIssuePageDto>
    @POST("api/orders/{orderId}/issues") suspend fun create(@Path("orderId") orderId: Long, @Body request: CreateSupportIssueRequestDto, @Tag generation: SessionGeneration? = null): Response<SupportIssueDto>
    @POST("api/issues/{id}/cancel") suspend fun cancel(@Path("id") id: Long, @Tag generation: SessionGeneration? = null): Response<SupportIssueDto>
}
