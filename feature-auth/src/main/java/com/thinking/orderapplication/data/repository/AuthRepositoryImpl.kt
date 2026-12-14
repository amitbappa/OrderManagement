package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.local.AccountLocalStateResetImpl
import com.thinking.orderapplication.data.remote.api.AuthApi
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.dto.LoginRequestDto
import com.thinking.orderapplication.data.remote.dto.RegisterRequestDto
import com.thinking.orderapplication.data.remote.dto.UserProfileResponseDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.UserProfile
import com.thinking.orderapplication.domain.repository.AuthRepository
import com.thinking.orderapplication.domain.notification.NotificationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val gson: Gson,
    private val notifications: NotificationRepository,
    private val accountLocalStateReset: AccountLocalStateResetImpl,
) : AuthRepository {
    override suspend fun getMyProfile(): ApiResult<UserProfile> =
        safeApiCall(authApi::getMyProfile).mapSuccess(UserProfileResponseDto::toDomain)

    override suspend fun register(
        name: String,
        phone: String,
        email: String,
        password: String,
    ): ApiResult<UserProfile> = safeApiCall {
        authApi.register(
            RegisterRequestDto(
                name = name,
                phone = phone,
                email = email,
                password = password,
            ),
        )
    }.mapSuccess(UserProfileResponseDto::toDomain)

    override suspend fun login(
        email: String,
        password: String,
    ): ApiResult<Unit> {
        return when (
            val result = safeApiCall {
                authApi.login(LoginRequestDto(email = email, password = password))
            }
        ) {
            is ApiResult.Success -> {
                val token = result.data.token
                if (token.isBlank()) {
                    ApiResult.Error("The server returned an empty authentication token.")
                } else {
                    accountLocalStateReset.signIn(token)
                    ApiResult.Success(Unit)
                }
            }

            is ApiResult.Error -> result
        }
    }

    override suspend fun logout() {
        val session = accountLocalStateReset.beginLogout() ?: return
        try {
            session.deviceId?.let { notifications.deactivateDevice(it) }
        } catch (exception: Exception) {
            if (exception is CancellationException) throw exception
        } finally {
            withContext(NonCancellable) { accountLocalStateReset.finishLogout(session) }
        }
    }

    private fun <T, R> ApiResult<T>.mapSuccess(transform: (T) -> R): ApiResult<R> = when (this) {
        is ApiResult.Success -> ApiResult.Success(transform(data))
        is ApiResult.Error -> this
    }

    private suspend fun <T> safeApiCall(
        request: suspend () -> Response<T>,
    ): ApiResult<T> {
        return try {
            val response = request()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiResult.Success(body)
            } else if (response.isSuccessful) {
                ApiResult.Error("The server returned an empty response.", response.code())
            } else {
                ApiResult.Error(
                    message = parseErrorMessage(response) ?: defaultMessage(response.code()),
                    statusCode = response.code(),
                )
            }
        } catch (_: IOException) {
            ApiResult.Error("Unable to reach the server. Check your connection and try again.")
        } catch (_: Exception) {
            ApiResult.Error("Something went wrong. Please try again.")
        }
    }

    private fun parseErrorMessage(response: Response<*>): String? {
        val rawBody = response.errorBody()?.string()?.takeIf(String::isNotBlank) ?: return null
        return runCatching {
            gson.fromJson(rawBody, ErrorResponseDto::class.java).message?.takeIf(String::isNotBlank)
        }.getOrNull()
    }

    private fun defaultMessage(statusCode: Int): String = when (statusCode) {
        400 -> "Please check the information you entered."
        401, 403 -> "Your email or password is incorrect."
        409 -> "An account with these details already exists."
        else -> "The server could not complete the request."
    }
}
