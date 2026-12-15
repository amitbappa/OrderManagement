package com.thinking.orderapplication.data.remote.interceptor

import com.thinking.orderapplication.data.local.AccountLocalStateResetImpl
import com.thinking.orderapplication.data.local.TokenManager
import com.thinking.orderapplication.domain.auth.SessionGeneration
import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val tokenManager: TokenManager,
    private val accountLocalStateReset: AccountLocalStateResetImpl,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val isPublicAuthRequest = request.url.encodedPath in PUBLIC_AUTH_PATHS
        val isPublicProductRequest =
            request.method == GET &&
                (request.url.encodedPath == PRODUCTS_PATH ||
                    request.url.encodedPath.startsWith("$PRODUCTS_PATH/"))
        val session = if (isPublicAuthRequest || isPublicProductRequest) null else runBlocking {
            tokenManager.currentSession()
        }
        val expectedGeneration = request.tag(SessionGeneration::class.java)
        if (expectedGeneration != null && expectedGeneration.id != session?.id) {
            throw IOException("The account session changed before the request was sent.")
        }
        val authenticatedRequest = if (session == null) {
            request
        } else {
            request.newBuilder()
                .header(AUTHORIZATION, "$BEARER_PREFIX${session.token}")
                .build()
        }
        val response = chain.proceed(authenticatedRequest)
        if (session != null && response.code == HTTP_UNAUTHORIZED) {
            runBlocking { accountLocalStateReset.rejectSession(session) }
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
