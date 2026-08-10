package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.UserProfile

interface AuthRepository {
    suspend fun getMyProfile(): ApiResult<UserProfile>

    suspend fun register(
        name: String,
        phone: String,
        email: String,
        password: String,
    ): ApiResult<UserProfile>

    suspend fun login(
        email: String,
        password: String,
    ): ApiResult<Unit>

    suspend fun logout()
}
