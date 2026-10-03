package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.AddressApi
import com.thinking.orderapplication.data.remote.dto.AddressRequestDto
import com.thinking.orderapplication.data.remote.dto.AddressResponseDto
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.domain.model.AddressInput
import com.thinking.orderapplication.domain.repository.AddressRepository
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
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
    accountStateRegistry: AccountScopedStateRegistry = AccountScopedStateRegistry(),
) : AddressRepository, AccountScopedStateCleaner {
    private val _addresses = MutableStateFlow<List<Address>>(emptyList())
    override val addresses: StateFlow<List<Address>> = _addresses.asStateFlow()

    init {
        accountStateRegistry.register(this)
    }

    override fun clearForAccountSwitch() {
        _addresses.value = emptyList()
    }

    override suspend fun getAddresses(): ApiResult<List<Address>> = try {
        val response = api.getAddresses()
        val body = response.body()
        when {
            response.isSuccessful && body != null -> ApiResult.Success(body.map { it.toDomain() }).also {
                _addresses.value = it.data
            }
            response.isSuccessful -> ApiResult.Error("The server returned an empty response.", response.code())
            else -> error(response)
        }
    } catch (_: IOException) {
        networkError()
    } catch (_: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }

    override suspend fun getAddress(addressId: Long): ApiResult<Address> =
        executeOne { api.getAddress(addressId) }

    override suspend fun createAddress(request: AddressInput): ApiResult<Address> =
        executeMutation { api.createAddress(request.toRequest()) }

    override suspend fun updateAddress(
        addressId: Long,
        request: AddressInput,
    ): ApiResult<Address> = executeMutation { api.updateAddress(addressId, request.toRequest()) }

    override suspend fun setDefault(addressId: Long): ApiResult<Address> =
        executeMutation { api.setDefault(addressId) }

    override suspend fun deleteAddress(addressId: Long): ApiResult<Unit> = try {
        val response = api.deleteAddress(addressId)
        if (response.isSuccessful) {
            getAddresses()
            ApiResult.Success(Unit)
        } else {
            error(response)
        }
    } catch (_: IOException) {
        networkError()
    } catch (_: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }

    private suspend fun executeMutation(
        request: suspend () -> Response<AddressResponseDto>,
    ): ApiResult<Address> {
        val result = executeOne(request)
        if (result is ApiResult.Success) getAddresses()
        return result
    }

    private suspend fun executeOne(
        request: suspend () -> Response<AddressResponseDto>,
    ): ApiResult<Address> = try {
        val response = request()
        val body = response.body()
        when {
            response.isSuccessful && body != null -> ApiResult.Success(body.toDomain())
            response.isSuccessful -> ApiResult.Error("The server returned an empty response.", response.code())
            else -> error(response)
        }
    } catch (_: IOException) {
        networkError()
    } catch (_: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }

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
