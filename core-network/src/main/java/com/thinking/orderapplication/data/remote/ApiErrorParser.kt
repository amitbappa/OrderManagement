package com.thinking.orderapplication.data.remote

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.dto.ErrorResponseDto
import com.thinking.orderapplication.domain.common.ApiResult
import retrofit2.Response

class ApiErrorParser(private val gson: Gson) {
    fun message(response: Response<*>): String? = response.errorBody()?.string()?.takeIf(String::isNotBlank)
        ?.let { runCatching { gson.fromJson(it, ErrorResponseDto::class.java).message }.getOrNull() }?.takeIf(String::isNotBlank)
    fun error(response: Response<*>, fallback: String): ApiResult.Error =
        ApiResult.Error(message(response) ?: fallback, response.code())
}
