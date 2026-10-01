package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.ProfileApi
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.dto.ProfileResponseDto
import com.thinking.orderapplication.data.remote.dto.UpdateProfileRequestDto
import com.thinking.orderapplication.data.remote.dto.DeleteAccountRequestDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.model.UserProfile
import com.thinking.orderapplication.domain.repository.ProfileRepository
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.common.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val api: ProfileApi,
    private val gson: Gson,
    accountStateRegistry: AccountScopedStateRegistry = AccountScopedStateRegistry(),
) : ProfileRepository, AccountScopedStateCleaner {
    private val _profile = MutableStateFlow<UserProfile?>(null)
    override val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    init {
        accountStateRegistry.register(this)
    }

    override fun clearForAccountSwitch() {
        _profile.value = null
    }

    override suspend fun getProfile(): ApiResult<UserProfile> = execute(api::getProfile)

    override suspend fun updateProfile(
        name: String,
        email: String,
        phone: String,
    ): ApiResult<UserProfile> = execute {
        api.updateProfile(UpdateProfileRequestDto(name, email, phone))
    }

    override suspend fun deleteAccount(currentPassword: String): ApiResult<Unit> = try {
        val response = api.deleteAccount(DeleteAccountRequestDto(currentPassword))
        if (response.isSuccessful) {
            _profile.value = null
            ApiResult.Success(Unit)
        } else {
            ApiResult.Error(
                parseError(response) ?: when (response.code()) {
                    400, 403 -> "Current password is incorrect."
                    401 -> "Your session has expired. Please log in again."
                    else -> "The account could not be deleted. Please try again."
                },
                response.code(),
            )
        }
    } catch (_: IOException) {
        ApiResult.Error("Unable to reach the server. Check your connection and try again.")
    } catch (_: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }

    private suspend fun execute(
        request: suspend () -> Response<ProfileResponseDto>,
    ): ApiResult<UserProfile> = try {
        val response = request()
        val body = response.body()
        when {
            response.isSuccessful && body != null -> ApiResult.Success(body.toDomain()).also {
                _profile.value = it.data
            }
            response.isSuccessful -> ApiResult.Error("The server returned an empty response.", response.code())
            else -> ApiResult.Error(parseError(response) ?: defaultMessage(response.code()), response.code())
        }
    } catch (_: IOException) {
        ApiResult.Error("Unable to reach the server. Check your connection and try again.")
    } catch (_: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }

    private fun parseError(response: Response<*>): String? = response.errorBody()?.string()
        ?.takeIf(String::isNotBlank)
        ?.let { runCatching { gson.fromJson(it, ErrorResponseDto::class.java).message }.getOrNull() }
        ?.takeIf(String::isNotBlank)

    private fun defaultMessage(status: Int) = when (status) {
        400 -> "Please check your profile information."
        401, 403 -> "Your session has expired. Please log in again."
        404 -> "The user profile was not found."
        409 -> "That email or phone number is already in use."
        else -> "The profile request could not be completed."
    }
}
