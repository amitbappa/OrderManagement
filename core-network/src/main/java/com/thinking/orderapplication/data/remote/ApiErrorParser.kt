package com.thinking.orderapplication.data.remote

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.domain.common.ApiErrorKind
import com.thinking.orderapplication.domain.common.ApiResult
import retrofit2.Response

class ApiErrorParser(private val gson: Gson) {
    fun message(response: Response<*>): String? = response.errorBody()?.string()?.takeIf(String::isNotBlank)
        ?.let { runCatching { gson.fromJson(it, ErrorResponseDto::class.java).message }.getOrNull() }?.takeIf(String::isNotBlank)
    fun error(response: Response<*>, fallback: String): ApiResult.Error =
        ApiResult.Error(message(response) ?: fallback, response.code())

    /** Use for feature routes that the restricted ingress can reject with an HTML 404. */
    fun featureError(
        response: Response<*>,
        unavailableMessage: String,
        fallback: (Int) -> String,
    ): ApiResult.Error {
        val status = response.code()
        val structured = response.errorBody()?.use { body ->
            val mediaType = body.contentType()
            if (status == 404 && mediaType?.type == "text" && mediaType.subtype == "html") {
                return ApiResult.Error(unavailableMessage, status, kind = ApiErrorKind.FEATURE_UNAVAILABLE)
            }
            if (mediaType?.type == "application" && (mediaType.subtype == "json" || mediaType.subtype.endsWith("+json"))) {
                runCatching { gson.fromJson(body.string(), ErrorResponseDto::class.java) }
                    .getOrNull()
                    ?.takeIf { it.status == status && !it.message.isNullOrBlank() }
            } else {
                null
            }
        }
        val kind = when {
            status == 401 -> ApiErrorKind.AUTHENTICATION_REQUIRED
            status == 403 -> ApiErrorKind.PERMISSION_DENIED
            status == 404 && structured != null -> ApiErrorKind.NOT_FOUND
            status in 500..599 -> ApiErrorKind.SERVER
            else -> ApiErrorKind.UNEXPECTED
        }
        val message = if (status == 401) "Your session has expired. Please log in again."
            else structured?.message ?: fallback(status)
        return ApiResult.Error(message, status, structured?.code, kind)
    }
}
