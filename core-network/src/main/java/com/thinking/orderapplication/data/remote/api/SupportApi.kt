package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.CreateSupportIssueRequestDto
import com.thinking.orderapplication.data.remote.dto.SupportIssueDto
import retrofit2.Response
import retrofit2.http.*

interface SupportApi {
    @GET("api/orders/{orderId}/issues") suspend fun forOrder(@Path("orderId") orderId: Long): Response<List<SupportIssueDto>>
    @POST("api/orders/{orderId}/issues") suspend fun create(@Path("orderId") orderId: Long, @Body request: CreateSupportIssueRequestDto): Response<SupportIssueDto>
    @POST("api/issues/{id}/cancel") suspend fun cancel(@Path("id") id: Long): Response<SupportIssueDto>
}
