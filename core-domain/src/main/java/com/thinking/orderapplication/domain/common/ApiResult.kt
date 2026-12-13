package com.thinking.orderapplication.domain.common

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(
        val message: String,
        val statusCode: Int? = null,
        val code: String? = null,
        val kind: ApiErrorKind? = null,
    ) : ApiResult<Nothing>
}

enum class ApiErrorKind {
    FEATURE_UNAVAILABLE,
    NOT_FOUND,
    AUTHENTICATION_REQUIRED,
    PERMISSION_DENIED,
    NETWORK,
    SERVER,
    UNEXPECTED,
}
