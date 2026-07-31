package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.data.remote.dto.UserProfileResponseDto
import com.thinking.orderapplication.ui.common.ApiResult

interface AuthRepository {
    suspend fun getMyProfile(): ApiResult<UserProfileResponseDto>

    suspend fun register(
        name: String,
        phone: String,
        email: String,
        password: String,
    ): ApiResult<UserProfileResponseDto>

    suspend fun login(
        email: String,
        password: String,
    ): ApiResult<Unit>

    suspend fun logout()
}
