package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.AddressApi
import com.thinking.orderapplication.data.remote.dto.AddressRequestDto
import com.thinking.orderapplication.data.remote.dto.AddressResponseDto
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.domain.model.AddressInput
import com.thinking.orderapplication.domain.repository.AddressRepository
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AddressRepositoryImpl @Inject constructor(
    private val api: AddressApi,
    private val gson: Gson,
    accountStateRegistry: AccountScopedStateRegistry,
    private val accountSession: AccountSession,
) : AddressRepository, AccountScopedStateCleaner {
    private val _addresses = MutableStateFlow<List<Address>>(emptyList())
    override val addresses: StateFlow<List<Address>> = _addresses.asStateFlow()

    init {
        accountStateRegistry.register(this)
    }

    override fun clearForAccountSwitch() {
        _addresses.value = emptyList()
    }

    override suspend fun getAddresses(): ApiResult<List<Address>> =
        inSession { generation -> refresh(generation) }

    override suspend fun getAddress(addressId: Long): ApiResult<Address> =
        inSession { generation -> decode(api.getAddress(addressId, generation), AddressResponseDto::toDomain) }

    override suspend fun createAddress(request: AddressInput): ApiResult<Address> =
        executeMutation { generation -> api.createAddress(request.toRequest(), generation) }

    override suspend fun updateAddress(
        addressId: Long,
        request: AddressInput,
    ): ApiResult<Address> = executeMutation { generation ->
        api.updateAddress(addressId, request.toRequest(), generation)
    }

    override suspend fun setDefault(addressId: Long): ApiResult<Address> =
        executeMutation { generation -> api.setDefault(addressId, generation) }

    override suspend fun deleteAddress(addressId: Long): ApiResult<Unit> = inSession { generation ->
        val response = api.deleteAddress(addressId, generation)
        if (response.isSuccessful) {
            refresh(generation)
            ApiResult.Success(Unit)
        } else {
            error(response)
        }
    }

    private suspend fun executeMutation(
        request: suspend (SessionGeneration) -> Response<AddressResponseDto>,
    ): ApiResult<Address> = inSession { generation ->
        val result = decode(request(generation), AddressResponseDto::toDomain)
        if (result is ApiResult.Success) refresh(generation)
        result
    }

    private suspend fun refresh(generation: SessionGeneration): ApiResult<List<Address>> = safely {
        // A mutation may have completed after teardown. Its refresh also carries the original tag.
        if (!accountSession.publishIfCurrent(generation) {}) return@safely sessionChanged()
        val result = decode(api.getAddresses(generation)) { body -> body.map { it.toDomain() } }
        if (result is ApiResult.Success &&
            !accountSession.publishIfCurrent(generation) { _addresses.value = result.data }
        ) sessionChanged() else result
    }

    private suspend fun <T> inSession(
        request: suspend (SessionGeneration) -> ApiResult<T>,
    ): ApiResult<T> = safely {
        val generation = coroutineContext[SessionGeneration] ?: accountSession.currentGeneration()
        if (generation == null) {
            ApiResult.Error("Your session has expired. Please log in again.", 401)
        } else {
            val result = request(generation)
            if (accountSession.publishIfCurrent(generation) {}) result else sessionChanged()
        }
    }

    private suspend fun <T> safely(request: suspend () -> ApiResult<T>): ApiResult<T> = try {
        request()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: IOException) {
        networkError()
    } catch (_: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }

    private fun <T, R> decode(response: Response<T>, transform: (T) -> R): ApiResult<R> {
        val body = response.body()
        return when {
            response.isSuccessful && body != null -> ApiResult.Success(transform(body))
            response.isSuccessful -> ApiResult.Error("The server returned an empty response.", response.code())
            else -> error(response)
        }
    }

    private fun sessionChanged() = ApiResult.Error("The account changed. Refresh your addresses.")

    private fun error(response: Response<*>): ApiResult.Error {
        val message = response.errorBody()?.string()?.takeIf(String::isNotBlank)?.let {
            runCatching { gson.fromJson(it, ErrorResponseDto::class.java).message }.getOrNull()
        }?.takeIf(String::isNotBlank)
        return ApiResult.Error(message ?: when (response.code()) {
            400 -> "Please check the address information."
            401, 403 -> "Your session has expired. Please log in again."
            404 -> "The address was not found."
            else -> "The address request could not be completed."
        }, response.code())
    }

    private fun networkError() = ApiResult.Error(
        "Unable to reach the server. Check your connection and try again.",
    )

    private fun AddressInput.toRequest() = AddressRequestDto(
        fullName = fullName,
        phone = phone,
        addressLine1 = addressLine1,
        addressLine2 = addressLine2,
        city = city,
        state = state,
        postalCode = postalCode,
        country = country,
        type = type,
        defaultAddress = defaultAddress,
        latitude = latitude,
        longitude = longitude,
    )
}
