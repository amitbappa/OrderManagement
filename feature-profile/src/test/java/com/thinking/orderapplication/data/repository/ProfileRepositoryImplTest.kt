package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.ProfileApi
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ProfileRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: ProfileRepositoryImpl
    private lateinit var accountStateRegistry: AccountScopedStateRegistry

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val gson = Gson()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ProfileApi::class.java)
        accountStateRegistry = AccountScopedStateRegistry()
        repository = ProfileRepositoryImpl(api, gson, accountStateRegistry)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `profile load update conflict validation auth and network map safely`() = runTest {
        server.enqueue(json(PROFILE_JSON))
        val loaded = repository.getProfile() as ApiResult.Success
        assertEquals("Amit", loaded.data.name)
        assertEquals(loaded.data, repository.profile.value)

        server.enqueue(json(PROFILE_JSON))
        val updated = repository.updateProfile("Amit", "a@b.com", "9999999999") as ApiResult.Success
        assertEquals("a@b.com", updated.data.email)

        listOf(400 to "Invalid phone number", 409 to "Email is already in use", 401 to "Unauthorized").forEach {
            server.enqueue(error(it.first, it.second))
            val result = repository.updateProfile("A", "x@y.com", "1234567") as ApiResult.Error
            assertEquals(it.first, result.statusCode)
            assertEquals(it.second, result.message)
        }

        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertEquals(
            "Unable to reach the server. Check your connection and try again.",
            (repository.getProfile() as ApiResult.Error).message,
        )
    }

    @Test
    fun `profile requests are user scoped and failure preserves cached profile`() = runTest {
        server.enqueue(json(PROFILE_JSON))
        val loaded = (repository.getProfile() as ApiResult.Success).data
        assertEquals("/api/profile", server.takeRequest().path)

        server.enqueue(error(500, "Profile temporarily unavailable"))
        val failed = repository.getProfile() as ApiResult.Error

        assertEquals(500, failed.statusCode)
        assertEquals(loaded, repository.profile.value)
        assertEquals("/api/profile", server.takeRequest().path)

        server.enqueue(json(PROFILE_JSON))
        repository.updateProfile("Amit", "a@b.com", "9999999999")
        val update = server.takeRequest()
        assertEquals("/api/profile", update.path)
        assertEquals("PUT", update.method)
        assertEquals(
            "{\"name\":\"Amit\",\"email\":\"a@b.com\",\"phone\":\"9999999999\"}",
            update.body.readUtf8(),
        )
    }

    @Test fun `account switch clears cached profile`() = runTest {
        server.enqueue(json(PROFILE_JSON))
        repository.getProfile()

        accountStateRegistry.clearForAccountSwitch()

        assertNull(repository.profile.value)
    }

    @Test
    fun `account deletion uses authenticated self endpoint and maps success password and network errors`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(ApiResult.Success(Unit), repository.deleteAccount("current-secret"))
        val success = server.takeRequest()
        assertEquals("DELETE", success.method)
        assertEquals("/api/users/me", success.path)
        assertEquals("{\"currentPassword\":\"current-secret\"}", success.body.readUtf8())

        server.enqueue(error(400, "Current password is incorrect"))
        val wrong = repository.deleteAccount("wrong") as ApiResult.Error
        assertEquals(400, wrong.statusCode)
        assertEquals("Current password is incorrect", wrong.message)

        server.shutdown()
        assertEquals(
            "Unable to reach the server. Check your connection and try again.",
            (repository.deleteAccount("secret") as ApiResult.Error).message,
        )
    }

    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)
    private fun error(code: Int, message: String) = MockResponse().setResponseCode(code)
        .setHeader("Content-Type", "application/json")
        .setBody("""{"message":"$message","status":$code,"timestamp":"2026-07-31T10:00:00"}""")

    private companion object {
        const val PROFILE_JSON = """{"id":2,"name":"Amit","email":"a@b.com","phone":"9999999999","role":"USER","createdAt":"2026-07-30T10:00:00","updatedAt":"2026-07-31T10:00:00"}"""
    }
}
