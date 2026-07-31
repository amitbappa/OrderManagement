package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.AuthenticationResponseDto
import com.thinking.orderapplication.data.remote.dto.LoginRequestDto
import com.thinking.orderapplication.data.remote.dto.RegisterRequestDto
import com.thinking.orderapplication.data.remote.dto.UserProfileResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET

interface AuthApi {
    @GET("api/users/me")
    suspend fun getMyProfile(): Response<UserProfileResponseDto>

    @POST("api/users")
    suspend fun register(
        @Body request: RegisterRequestDto,
    ): Response<UserProfileResponseDto>

    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequestDto,
    ): Response<AuthenticationResponseDto>
}
