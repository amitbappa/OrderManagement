package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.data.remote.dto.AddressRequestDto
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.ui.common.ApiResult
import kotlinx.coroutines.flow.StateFlow

interface AddressRepository {
    val addresses: StateFlow<List<Address>>
    suspend fun getAddresses(): ApiResult<List<Address>>
    suspend fun getAddress(addressId: Long): ApiResult<Address>
    suspend fun createAddress(request: AddressRequestDto): ApiResult<Address>
    suspend fun updateAddress(addressId: Long, request: AddressRequestDto): ApiResult<Address>
    suspend fun deleteAddress(addressId: Long): ApiResult<Unit>
    suspend fun setDefault(addressId: Long): ApiResult<Address>
}
