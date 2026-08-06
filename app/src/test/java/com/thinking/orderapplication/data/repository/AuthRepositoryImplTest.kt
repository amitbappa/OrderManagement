package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.local.TokenManager
import com.thinking.orderapplication.data.remote.api.AuthApi
import com.thinking.orderapplication.data.remote.dto.AuthenticationResponseDto
import com.thinking.orderapplication.domain.common.ApiResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class AuthRepositoryImplTest {
    private lateinit var authApi: AuthApi
    private lateinit var tokenManager: TokenManager
    private lateinit var repository: AuthRepositoryImpl

    @Before
    fun setUp() {
        authApi = mockk()
        tokenManager = mockk(relaxed = true)
        repository = AuthRepositoryImpl(authApi, tokenManager, Gson())
    }

    @Test
    fun `successful login saves returned token`() = runTest {
        coEvery { authApi.login(any()) } returns
            Response.success(AuthenticationResponseDto("signed-jwt-token"))

        val result = repository.login("customer@example.com", "secret123")

        assertTrue(result is ApiResult.Success)
        coVerify(exactly = 1) { tokenManager.saveToken("signed-jwt-token") }
    }

    @Test
    fun `failed login does not save token and uses backend message`() = runTest {
        val errorBody =
            """{"message":"Something went wrong","status":500,"timestamp":"2026-07-30T20:30:00"}"""
                .toResponseBody("application/json".toMediaType())
        coEvery { authApi.login(any()) } returns Response.error(500, errorBody)

        val result = repository.login("customer@example.com", "wrong-password")

        assertEquals("Something went wrong", (result as ApiResult.Error).message)
        coVerify(exactly = 0) { tokenManager.saveToken(any()) }
    }

    @Test
    fun `empty token is rejected`() = runTest {
        coEvery { authApi.login(any()) } returns
            Response.success(AuthenticationResponseDto(""))

        val result = repository.login("customer@example.com", "secret123")

        assertTrue(result is ApiResult.Error)
        coVerify(exactly = 0) { tokenManager.saveToken(any()) }
    }
}
