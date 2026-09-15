package com.thinking.orderapplication.data.remote.api

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.dto.NotificationDeviceRequestDto
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class NotificationApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: NotificationApi

    @Before fun setUp() {
        server = MockWebServer(); server.start()
        api = Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(Gson())).build()
            .create(NotificationApi::class.java)
    }

    @After fun tearDown() = server.shutdown()

    @Test fun `customer inbox uses authenticated customer scoped endpoints`() = runTest {
        server.enqueue(json(PAGE_JSON)); api.list(1, 20)
        assertEquals("/api/notifications?page=1&size=20", server.takeRequest().path)
        server.enqueue(json("""{"unreadCount":2}""")); api.unreadCount()
        assertEquals("/api/notifications/unread-count", server.takeRequest().path)
        server.enqueue(json(NOTIFICATION_JSON)); api.markRead("event-id")
        assertEquals("PATCH", server.takeRequest().method)
        server.enqueue(json("""{"markedRead":2}""")); api.markAllRead()
        assertEquals("/api/notifications/read-all", server.takeRequest().path)
    }

    @Test fun `device registration serializes only token installation platform and safe reassignment proof`() = runTest {
        server.enqueue(json("""{"id":"device-id","platform":"ANDROID","active":true}"""))

        api.registerDevice(NotificationDeviceRequestDto("fcm-token", "installation-id"))
        val request = server.takeRequest()

        assertEquals("/api/notifications/devices", request.path)
        assertEquals("POST", request.method)
        assertEquals(
            "{\"token\":\"fcm-token\",\"installationId\":\"installation-id\",\"platform\":\"ANDROID\",\"allowInstallationReassignment\":false}",
            request.body.readUtf8(),
        )
        assertFalse(request.headers.toString().contains("secret", ignoreCase = true))

        server.enqueue(json("""{"id":"device-id","platform":"ANDROID","active":true}"""))
        api.registerDevice(
            NotificationDeviceRequestDto(
                "rotated-token",
                "installation-id",
                allowInstallationReassignment = true,
                reassignmentDeviceId = "opaque-device-id",
            ),
        )
        assertEquals(
            "{\"token\":\"rotated-token\",\"installationId\":\"installation-id\",\"platform\":\"ANDROID\",\"allowInstallationReassignment\":true,\"reassignmentDeviceId\":\"opaque-device-id\"}",
            server.takeRequest().body.readUtf8(),
        )
    }

    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)

    companion object {
        const val NOTIFICATION_JSON = """{"id":"event-id","type":"CUSTOMER_COD_DUE","title":"Payment due on delivery","body":"Pay when delivered.","orderId":41,"orderChannel":"FOOD","read":false,"createdAt":"2026-09-02T10:00:00"}"""
        const val PAGE_JSON = """{"content":[$NOTIFICATION_JSON],"number":1,"totalPages":2,"totalElements":21,"last":true}"""
    }
}
