package com.thinking.orderapplication.data.remote.interceptor

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.local.AccountLocalStateResetImpl
import com.thinking.orderapplication.data.local.TokenManager
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.SessionGeneration
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class AuthInterceptorTest {
    @get:Rule val temporaryFolder = TemporaryFolder()
    private lateinit var server: MockWebServer
    private lateinit var scope: CoroutineScope
    private lateinit var storage: TokenManager
    private lateinit var account: AccountLocalStateResetImpl
    private val clearCount = AtomicInteger()

    @Before fun setUp() {
        server = MockWebServer().also { it.start() }
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val file = temporaryFolder.root.resolve("auth.preferences_pb")
        storage = TokenManager(PreferenceDataStoreFactory.create(scope = scope) { file })
        val registry = AccountScopedStateRegistry().apply { register { clearCount.incrementAndGet() } }
        account = AccountLocalStateResetImpl(storage, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), registry)
    }

    @After fun tearDown() {
        server.shutdown()
        scope.cancel()
    }

    @Test fun `valid token is attached and successful response preserves it`() {
        signIn("abc123")
        server.enqueue(MockResponse().setResponseCode(200))

        client().newCall(protectedRequest()).execute().use { response ->
            assertEquals(200, response.code)
        }

        assertEquals("Bearer abc123", server.takeRequest().getHeader("Authorization"))
        assertEquals("abc123", currentToken())
        assertEquals(0, clearCount.get())
    }

    @Test fun `stale Cart tag cannot send a request with replacement credentials`() = runBlocking {
        account.signIn("first")
        val oldGeneration = checkNotNull(storage.currentGeneration())
        account.signIn("replacement")
        val oldRequest = protectedRequest().newBuilder()
            .tag(SessionGeneration::class.java, oldGeneration)
            .build()
        val httpClient = client()

        val failure = runCatching { httpClient.newCall(oldRequest).execute().close() }.exceptionOrNull()
        assertTrue(failure is IOException)
        assertEquals(0, server.requestCount)

        server.enqueue(MockResponse().setResponseCode(200))
        val currentRequest = oldRequest.newBuilder()
            .tag(SessionGeneration::class.java, storage.currentGeneration())
            .build()
        httpClient.newCall(currentRequest).execute().use { assertEquals(200, it.code) }
        assertEquals("Bearer replacement", server.takeRequest().getHeader("Authorization"))
    }

    @Test fun `missing token sends no authorization header`() {
        server.enqueue(MockResponse().setResponseCode(200))

        client().newCall(protectedRequest()).execute().close()

        assertNull(server.takeRequest().getHeader("Authorization"))
        assertNull(currentToken())
    }

    @Test fun `authenticated protected 401 clears token and returns original response without retry`() {
        signIn("abc123")
        server.enqueue(MockResponse().setResponseCode(401).setBody("expired"))

        client().newCall(protectedRequest()).execute().use { response ->
            assertEquals(401, response.code)
            assertEquals("expired", response.body.string())
        }

        assertEquals("Bearer abc123", server.takeRequest().getHeader("Authorization"))
        assertNull(currentToken())
        assertEquals(1, clearCount.get())
        assertEquals(1, server.requestCount)
    }

    @Test fun `403 and 500 do not clear token`() {
        listOf(403, 500).forEach { status ->
            if (currentToken() == null) signIn("abc123")
            server.enqueue(MockResponse().setResponseCode(status))
            client().newCall(protectedRequest()).execute().close()
            assertEquals("status $status", "abc123", currentToken())
            assertEquals(0, clearCount.get())
        }
    }

    @Test fun `network failure does not clear token`() {
        signIn("abc123")
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        val client = client()
        runCatching { client.newCall(protectedRequest()).execute().close() }
            .onSuccess { throw AssertionError("Expected IOException") }
            .onFailure { error -> if (error !is IOException) throw error }

        assertEquals("abc123", currentToken())
        assertEquals(0, clearCount.get())
        server.enqueue(MockResponse().setResponseCode(200))
        client.newCall(protectedRequest()).execute().use { assertEquals(200, it.code) }
        assertEquals("abc123", currentToken())
    }

    @Test fun `public login and registration 401 preserve existing token`() {
        listOf("/api/auth/login", "/api/users").forEach { path ->
            if (currentToken() == null) signIn("existing")
            server.enqueue(MockResponse().setResponseCode(401))
            val request = Request.Builder().url(server.url(path)).post(ByteArray(0).toRequestBody()).build()
            client().newCall(request).execute().close()
            assertNull(server.takeRequest().getHeader("Authorization"))
            assertEquals("existing", currentToken())
            assertEquals(0, clearCount.get())
        }
    }

    @Test fun `public product GET 401 preserves existing token`() {
        signIn("existing")
        server.enqueue(MockResponse().setResponseCode(401))

        client().newCall(
            Request.Builder().url(server.url("/api/products/10")).get().build(),
        ).execute().close()

        assertNull(server.takeRequest().getHeader("Authorization"))
        assertEquals("existing", currentToken())
        assertEquals(0, clearCount.get())
    }

    @Test fun `protected request without token receiving 401 does not clear`() {
        server.enqueue(MockResponse().setResponseCode(401))
        client().newCall(protectedRequest()).execute().close()
        assertEquals(0, clearCount.get())
    }

    @Test fun `concurrent authenticated 401 responses clear the session once`() = runBlocking {
        account.signIn("issued-bearer")
        val arrived = CountDownLatch(4)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                arrived.countDown()
                check(arrived.await(5, TimeUnit.SECONDS))
                return MockResponse().setResponseCode(401)
            }
        }
        val client = client()
        List(4) {
            async(Dispatchers.IO) { client.newCall(protectedRequest()).execute().use { it.code } }
        }.awaitAll().forEach { assertEquals(401, it) }

        repeat(4) { assertEquals("Bearer issued-bearer", server.takeRequest().getHeader("Authorization")) }
        assertNull(storage.currentToken())
        assertEquals(1, clearCount.get())
    }

    @Test fun `late 401 does not clear a new login even when the issuer returns the same bearer`() = runBlocking {
        account.signIn("unchanged-bearer")
        val arrived = CountDownLatch(1)
        val release = CountDownLatch(1)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                arrived.countDown()
                check(release.await(5, TimeUnit.SECONDS))
                return MockResponse().setResponseCode(401)
            }
        }
        val call = async(Dispatchers.IO) { client().newCall(protectedRequest()).execute().use { it.code } }
        try {
            assertTrue(arrived.await(5, TimeUnit.SECONDS))
            account.signIn("unchanged-bearer")
            val newSession = checkNotNull(storage.homeSession.first().id)
            storage.saveHomePreview(newSession, OrderChannel.MARKET)
        } finally {
            release.countDown()
        }
        assertEquals(401, call.await())
        assertEquals("unchanged-bearer", storage.currentToken())
        assertEquals(OrderChannel.MARKET, storage.homeSession.first().previewChannel)
        assertEquals(1, clearCount.get()) // Only the sign-in replacement cleared earlier account state.
    }

    private fun signIn(token: String) = runBlocking { account.signIn(token) }

    private fun currentToken(): String? = runBlocking { storage.currentToken() }

    private fun client() = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(storage, account))
        .build()

    private fun protectedRequest() = Request.Builder().url(server.url("/api/cart")).get().build()
}
