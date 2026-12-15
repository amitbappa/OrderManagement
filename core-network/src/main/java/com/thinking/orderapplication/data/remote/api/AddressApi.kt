package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.AddressRequestDto
import com.thinking.orderapplication.data.remote.dto.AddressResponseDto
import com.thinking.orderapplication.domain.auth.SessionGeneration
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Tag

interface AddressApi {
    @GET("api/addresses")
    suspend fun getAddresses(@Tag generation: SessionGeneration): Response<List<AddressResponseDto>>

    @GET("api/addresses/{addressId}")
    suspend fun getAddress(
        @Path("addressId") addressId: Long,
        @Tag generation: SessionGeneration,
    ): Response<AddressResponseDto>

    @POST("api/addresses")
    suspend fun createAddress(
        @Body request: AddressRequestDto,
        @Tag generation: SessionGeneration,
    ): Response<AddressResponseDto>

    @PUT("api/addresses/{addressId}")
    suspend fun updateAddress(
        @Path("addressId") addressId: Long,
        @Body request: AddressRequestDto,
        @Tag generation: SessionGeneration,
    ): Response<AddressResponseDto>

    @DELETE("api/addresses/{addressId}")
    suspend fun deleteAddress(
        @Path("addressId") addressId: Long,
        @Tag generation: SessionGeneration,
    ): Response<Unit>

    @PUT("api/addresses/{addressId}/default")
    suspend fun setDefault(
        @Path("addressId") addressId: Long,
        @Tag generation: SessionGeneration,
    ): Response<AddressResponseDto>
}
