package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.ProfileResponseDto
import com.thinking.orderapplication.data.remote.dto.UpdateProfileRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

interface ProfileApi {
    @GET("api/profile")
    suspend fun getProfile(): Response<ProfileResponseDto>

    @PUT("api/profile")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequestDto,
    ): Response<ProfileResponseDto>
}
