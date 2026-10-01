package com.thinking.orderapplication.data.remote.interceptor

import com.thinking.orderapplication.data.local.TokenStorage
import com.thinking.orderapplication.domain.auth.AccountLocalStateReset
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

class AuthInterceptorTest {
    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer().also { it.start() } }
    @After fun tearDown() { server.shutdown() }

    @Test fun `valid token is attached and successful response preserves it`() {
        val storage = FakeTokenStorage("abc123")
        server.enqueue(MockResponse().setResponseCode(200))

        client(storage).newCall(protectedRequest()).execute().use { response ->
            assertEquals(200, response.code)
        }

        assertEquals("Bearer abc123", server.takeRequest().getHeader("Authorization"))
        assertEquals("abc123", storage.value)
        assertEquals(0, storage.clearCount.get())
    }

    @Test fun `missing token sends no authorization header`() {
        val storage = FakeTokenStorage(null)
        server.enqueue(MockResponse().setResponseCode(200))

        client(storage).newCall(protectedRequest()).execute().close()

        assertNull(server.takeRequest().getHeader("Authorization"))
        assertNull(storage.value)
    }

    @Test fun `authenticated protected 401 clears token and returns original response without retry`() {
        val storage = FakeTokenStorage("abc123")
        server.enqueue(MockResponse().setResponseCode(401).setBody("expired"))

        client(storage).newCall(protectedRequest()).execute().use { response ->
            assertEquals(401, response.code)
            assertEquals("expired", response.body.string())
        }

        assertEquals("Bearer abc123", server.takeRequest().getHeader("Authorization"))
        assertNull(storage.value)
        assertEquals(1, storage.clearCount.get())
        assertEquals(1, server.requestCount)
    }

    @Test fun `403 and 500 do not clear token`() {
        listOf(403, 500).forEach { status ->
            val storage = FakeTokenStorage("abc123")
            server.enqueue(MockResponse().setResponseCode(status))
            client(storage).newCall(protectedRequest()).execute().close()
            assertEquals("status $status", "abc123", storage.value)
            assertEquals(0, storage.clearCount.get())
        }
    }

    @Test fun `network failure does not clear token`() {
        val storage = FakeTokenStorage("abc123")
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        runCatching { client(storage).newCall(protectedRequest()).execute().close() }
            .onSuccess { throw AssertionError("Expected IOException") }
            .onFailure { error -> if (error !is IOException) throw error }

        assertEquals("abc123", storage.value)
        assertEquals(0, storage.clearCount.get())
    }

    @Test fun `public login and registration 401 preserve existing token`() {
        listOf("/api/auth/login", "/api/users").forEach { path ->
            val storage = FakeTokenStorage("existing")
            server.enqueue(MockResponse().setResponseCode(401))
            val request = Request.Builder().url(server.url(path)).post(ByteArray(0).toRequestBody()).build()
            client(storage).newCall(request).execute().close()
            assertNull(server.takeRequest().getHeader("Authorization"))
            assertEquals("existing", storage.value)
            assertEquals(0, storage.clearCount.get())
        }
    }

    @Test fun `public product GET 401 preserves existing token`() {
        val storage = FakeTokenStorage("existing")
        server.enqueue(MockResponse().setResponseCode(401))

        client(storage).newCall(
            Request.Builder().url(server.url("/api/products/10")).get().build(),
        ).execute().close()

        assertNull(server.takeRequest().getHeader("Authorization"))
        assertEquals("existing", storage.value)
        assertEquals(0, storage.clearCount.get())
    }

    @Test fun `protected request without token receiving 401 does not clear`() {
        val storage = FakeTokenStorage(null)
        server.enqueue(MockResponse().setResponseCode(401))
        client(storage).newCall(protectedRequest()).execute().close()
        assertEquals(0, storage.clearCount.get())
    }

    @Test fun `concurrent 401 responses converge to stable signed out state`() = runBlocking {
        val storage = FakeTokenStorage("abc123")
        repeat(4) { server.enqueue(MockResponse().setResponseCode(401)) }
        val client = client(storage)

        List(4) { async { client.newCall(protectedRequest()).execute().use { it.code } } }
            .awaitAll()
            .forEach { assertEquals(401, it) }

        assertNull(storage.value)
        assertEquals(4, server.requestCount)
    }

    private fun client(storage: TokenStorage) = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(storage, AccountLocalStateReset { _ -> storage.clearToken() }))
        .build()

    private fun protectedRequest() = Request.Builder().url(server.url("/api/cart")).get().build()

    private class FakeTokenStorage(initial: String?) : TokenStorage {
        private val state = MutableStateFlow(initial)
        val clearCount = AtomicInteger()
        val value get() = state.value
        override val token: Flow<String?> = state
        override suspend fun currentToken(): String? = state.value
        override suspend fun saveToken(token: String) { state.value = token }
        override suspend fun clearToken() { clearCount.incrementAndGet(); state.value = null }
    }
}
