package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.AddressRequestDto
import com.thinking.orderapplication.data.remote.dto.AddressResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface AddressApi {
    @GET("api/addresses")
    suspend fun getAddresses(): Response<List<AddressResponseDto>>

    @GET("api/addresses/{addressId}")
    suspend fun getAddress(@Path("addressId") addressId: Long): Response<AddressResponseDto>

    @POST("api/addresses")
    suspend fun createAddress(
        @Body request: AddressRequestDto,
    ): Response<AddressResponseDto>

    @PUT("api/addresses/{addressId}")
    suspend fun updateAddress(
        @Path("addressId") addressId: Long,
        @Body request: AddressRequestDto,
    ): Response<AddressResponseDto>

    @DELETE("api/addresses/{addressId}")
    suspend fun deleteAddress(@Path("addressId") addressId: Long): Response<Unit>

    @PUT("api/addresses/{addressId}/default")
    suspend fun setDefault(@Path("addressId") addressId: Long): Response<AddressResponseDto>
}
