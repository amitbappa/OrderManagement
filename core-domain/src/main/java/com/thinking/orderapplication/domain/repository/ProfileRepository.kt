package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.UserProfile
import com.thinking.orderapplication.domain.common.ApiResult
import kotlinx.coroutines.flow.StateFlow

interface ProfileRepository {
    val profile: StateFlow<UserProfile?>
    suspend fun getProfile(): ApiResult<UserProfile>
    suspend fun updateProfile(name: String, email: String, phone: String): ApiResult<UserProfile>
    suspend fun deleteAccount(currentPassword: String): ApiResult<Unit>
}
