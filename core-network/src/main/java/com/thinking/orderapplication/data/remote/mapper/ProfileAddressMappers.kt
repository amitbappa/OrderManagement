package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.AddressResponseDto
import com.thinking.orderapplication.data.remote.dto.ProfileResponseDto
import com.thinking.orderapplication.data.remote.dto.UserProfileResponseDto
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.domain.model.UserProfile

fun ProfileResponseDto.toDomain(): UserProfile = UserProfile(
    id, name, email, phone, role, createdAt, updatedAt,
)

fun UserProfileResponseDto.toDomain(): UserProfile = UserProfile(
    id = id,
    name = name,
    email = email,
    phone = phone,
    role = role,
    createdAt = createdAt,
    updatedAt = null,
)

fun AddressResponseDto.toDomain(): Address = Address(
    id = id,
    fullName = fullName,
    phone = phone,
    addressLine1 = addressLine1,
    addressLine2 = addressLine2,
    city = city,
    state = state,
    postalCode = postalCode,
    country = country,
    type = type,
    isDefault = defaultAddress,
    createdAt = createdAt,
    updatedAt = updatedAt,
    latitude = latitude,
    longitude = longitude,
)
