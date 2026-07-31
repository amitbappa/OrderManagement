package com.thinking.orderapplication.data.remote.interceptor

import com.thinking.orderapplication.data.local.TokenManager
import io.mockk.coEvery
import io.mockk.mockk
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AuthInterceptorTest {
    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val tokenManager = mockk<TokenManager>()
        coEvery { tokenManager.currentToken() } returns "signed-jwt-token"
        client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))
            .build()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `public product GET omits authorization header`() {
        server.enqueue(MockResponse())

        client.newCall(
            Request.Builder()
                .url(server.url("/api/products/10"))
                .get()
                .build(),
        ).execute().close()

        assertNull(server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `protected request receives bearer token`() {
        server.enqueue(MockResponse())

        client.newCall(
            Request.Builder()
                .url(server.url("/api/cart"))
                .get()
                .build(),
        ).execute().close()

        assertEquals(
            "Bearer signed-jwt-token",
            server.takeRequest().getHeader("Authorization"),
        )
    }

    @Test
    fun `checkout request uses existing bearer interceptor`() {
        server.enqueue(MockResponse())

        client.newCall(
            Request.Builder()
                .url(server.url("/api/cart/checkout"))
                .post(ByteArray(0).toRequestBody(null))
                .build(),
        ).execute().close()

        assertEquals(
            "Bearer signed-jwt-token",
            server.takeRequest().getHeader("Authorization"),
        )
    }

    @Test
    fun `order history and details use existing bearer interceptor`() {
        repeat(2) { server.enqueue(MockResponse()) }

        listOf("/api/orders/my", "/api/orders/7").forEach { path ->
            client.newCall(
                Request.Builder()
                    .url(server.url(path))
                    .get()
                    .build(),
            ).execute().close()
            assertEquals(
                "Bearer signed-jwt-token",
                server.takeRequest().getHeader("Authorization"),
            )
        }
    }

    @Test
    fun `review read is public while review mutations use existing bearer interceptor`() {
        repeat(4) { server.enqueue(MockResponse()) }

        client.newCall(
            Request.Builder()
                .url(server.url("/api/products/5/reviews"))
                .get()
                .build(),
        ).execute().close()
        assertNull(server.takeRequest().getHeader("Authorization"))

        val mutationRequests = listOf(
            Request.Builder()
                .url(server.url("/api/products/5/reviews"))
                .post("""{"rating":5}""".toRequestBody())
                .build(),
            Request.Builder()
                .url(server.url("/api/reviews/7"))
                .put("""{"rating":4}""".toRequestBody())
                .build(),
            Request.Builder()
                .url(server.url("/api/reviews/7"))
                .delete()
                .build(),
        )
        mutationRequests.forEach { request ->
            client.newCall(request).execute().close()
            assertEquals(
                "Bearer signed-jwt-token",
                server.takeRequest().getHeader("Authorization"),
            )
        }
    }

    @Test
    fun `all wishlist requests use existing bearer interceptor`() {
        repeat(3) { server.enqueue(MockResponse()) }
        val requests = listOf(
            Request.Builder().url(server.url("/api/wishlist")).get().build(),
            Request.Builder()
                .url(server.url("/api/wishlist/products/5"))
                .post(ByteArray(0).toRequestBody(null))
                .build(),
            Request.Builder()
                .url(server.url("/api/wishlist/products/5"))
                .delete()
                .build(),
        )
        requests.forEach { request ->
            client.newCall(request).execute().close()
            assertEquals(
                "Bearer signed-jwt-token",
                server.takeRequest().getHeader("Authorization"),
            )
        }
    }

    @Test
    fun `profile address and address checkout requests use existing bearer interceptor`() {
        repeat(4) { server.enqueue(MockResponse()) }
        val requests = listOf(
            Request.Builder().url(server.url("/api/profile")).get().build(),
            Request.Builder().url(server.url("/api/addresses")).get().build(),
            Request.Builder().url(server.url("/api/addresses/3/default")).put(ByteArray(0).toRequestBody(null)).build(),
            Request.Builder().url(server.url("/api/cart/checkout")).post("{\"addressId\":3}".toRequestBody()).build(),
        )
        requests.forEach { request ->
            client.newCall(request).execute().close()
            assertEquals("Bearer signed-jwt-token", server.takeRequest().getHeader("Authorization"))
        }
    }
}
