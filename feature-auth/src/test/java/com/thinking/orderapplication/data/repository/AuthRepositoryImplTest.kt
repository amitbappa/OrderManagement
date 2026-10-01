package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.local.TokenManager
import com.thinking.orderapplication.data.local.NotificationDeviceStorage
import com.thinking.orderapplication.domain.notification.NotificationRepository
import com.thinking.orderapplication.domain.auth.AccountLocalStateReset
import com.thinking.orderapplication.data.remote.api.AuthApi
import com.thinking.orderapplication.data.remote.dto.AuthenticationResponseDto
import com.thinking.orderapplication.data.remote.dto.UserProfileResponseDto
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
import java.io.IOException

class AuthRepositoryImplTest {
    private lateinit var authApi: AuthApi
    private lateinit var tokenManager: TokenManager
    private lateinit var repository: AuthRepositoryImpl
    private lateinit var notifications: NotificationRepository
    private lateinit var notificationDevices: NotificationDeviceStorage
    private lateinit var accountReset: AccountLocalStateReset

    @Before
    fun setUp() {
        authApi = mockk()
        tokenManager = mockk(relaxed = true)
        notifications = mockk(relaxed = true)
        notificationDevices = mockk(relaxed = true)
        accountReset = mockk(relaxed = true)
        repository = AuthRepositoryImpl(authApi, tokenManager, Gson(), notifications, notificationDevices, accountReset)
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

    @Test
    fun `registration and profile responses map to domain without storing token`() = runTest {
        val response = UserProfileResponseDto(
            id = 7,
            name = "Customer",
            phone = "9876543210",
            email = "customer@example.com",
            role = "USER",
            createdAt = "2026-08-08T10:00:00",
        )
        coEvery { authApi.register(any()) } returns Response.success(response)
        coEvery { authApi.getMyProfile() } returns Response.success(response)

        val registered = repository.register("Customer", "9876543210", "customer@example.com", "secret123")
        val profile = repository.getMyProfile()

        assertEquals(7L, (registered as ApiResult.Success).data.id)
        assertEquals("customer@example.com", (profile as ApiResult.Success).data.email)
        coVerify(exactly = 0) { tokenManager.saveToken(any()) }
    }

    @Test
    fun `network failure is safe and does not store token`() = runTest {
        coEvery { authApi.login(any()) } throws IOException("offline")

        val result = repository.login("customer@example.com", "secret123")

        assertEquals(
            "Unable to reach the server. Check your connection and try again.",
            (result as ApiResult.Error).message,
        )
        coVerify(exactly = 0) { tokenManager.saveToken(any()) }
    }

    @Test
    fun `logout deactivates device retains handoff proof and clears local token`() = runTest {
        coEvery { notificationDevices.currentDeviceId() } returns "device-id"
        coEvery { notifications.deactivateDevice("device-id") } returns ApiResult.Success(Unit)
        repository.logout()
        coVerify(exactly = 1) { notifications.deactivateDevice("device-id") }
        coVerify(exactly = 1) { notificationDevices.allowReassignment() }
        coVerify(exactly = 0) { notificationDevices.clearDeviceId() }
        coVerify(exactly = 1) { accountReset.clearAccountState(true) }
    }

    @Test
    fun `logout still permits safe handoff when device deactivation fails`() = runTest {
        coEvery { notificationDevices.currentDeviceId() } returns "device-id"
        coEvery { notifications.deactivateDevice("device-id") } throws IOException("offline")

        repository.logout()

        coVerify(exactly = 1) { notifications.deactivateDevice("device-id") }
        coVerify(exactly = 1) { notificationDevices.allowReassignment() }
        coVerify(exactly = 0) { notificationDevices.clearDeviceId() }
        coVerify(exactly = 1) { accountReset.clearAccountState(true) }
    }

    @Test
    fun `logout permits token proven legacy handoff when server device id is missing`() = runTest {
        coEvery { notificationDevices.currentDeviceId() } returns null

        repository.logout()

        coVerify(exactly = 1) { notificationDevices.allowReassignment() }
        coVerify(exactly = 0) { notifications.deactivateDevice(any()) }
        coVerify(exactly = 1) { accountReset.clearAccountState(true) }
    }
}
