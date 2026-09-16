package com.thinking.orderapplication.data.remote.interceptor

import com.thinking.orderapplication.data.local.TokenStorage
import com.thinking.orderapplication.domain.auth.AccountLocalStateReset
import com.thinking.orderapplication.domain.auth.clearAccountState
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val tokenManager: TokenStorage,
    private val accountLocalStateReset: AccountLocalStateReset,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val isPublicAuthRequest = request.url.encodedPath in PUBLIC_AUTH_PATHS
        val isPublicProductRequest =
            request.method == GET &&
                (request.url.encodedPath == PRODUCTS_PATH ||
                    request.url.encodedPath.startsWith("$PRODUCTS_PATH/"))
        val token = if (isPublicAuthRequest || isPublicProductRequest) null else runBlocking {
            tokenManager.currentToken()
        }
        val authenticatedRequest = if (token.isNullOrBlank()) {
            request
        } else {
            request.newBuilder()
                .header(AUTHORIZATION, "$BEARER_PREFIX$token")
                .build()
        }
        val response = chain.proceed(authenticatedRequest)
        if (!isPublicAuthRequest && !isPublicProductRequest && !token.isNullOrBlank() &&
            response.code == HTTP_UNAUTHORIZED
        ) {
            runBlocking { accountLocalStateReset.clearAccountState() }
        }
        return response
    }

    private companion object {
        const val AUTHORIZATION = "Authorization"
        const val BEARER_PREFIX = "Bearer "
        const val GET = "GET"
        const val HTTP_UNAUTHORIZED = 401
        const val PRODUCTS_PATH = "/api/products"
        val PUBLIC_AUTH_PATHS = setOf("/api/users", "/api/auth/login")
    }
}
