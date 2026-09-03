package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.NotificationApi
import com.thinking.orderapplication.data.remote.dto.*
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.notification.NotificationType
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class NotificationRepositoryImplTest {
    private val api: NotificationApi = mockk()
    private val repository = NotificationRepositoryImpl(api, Gson())

    @Test fun `notification mapping preserves safe order identity and unknown types degrade safely`() = runTest {
        coEvery { api.list(0, 20) } returns Response.success(NotificationPageDto(content = listOf(
            NotificationDto("id", "FUTURE_EVENT", "Update", "Safe body", 41, "FOOD", false, "now"),
        )))

        val result = repository.list() as ApiResult.Success

        assertEquals(NotificationType.UNKNOWN, result.data.notifications.single().type)
        assertEquals(41L, result.data.notifications.single().orderId)
    }

    @Test fun `token registration returns opaque server device id and handles network failure`() = runTest {
        coEvery { api.registerDevice(any()) } returns Response.success(
            NotificationDeviceResponseDto("device-id", "ANDROID", true),
        )
        assertEquals("device-id", (repository.registerDevice("token", "installation") as ApiResult.Success).data)

        coEvery { api.unreadCount() } throws IOException("offline")
        assertTrue(repository.unreadCount() is ApiResult.Error)
    }
}
