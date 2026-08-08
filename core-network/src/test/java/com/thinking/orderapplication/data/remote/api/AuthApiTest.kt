package com.thinking.orderapplication.data.remote.api

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.thinking.orderapplication.data.remote.dto.LoginRequestDto
import com.thinking.orderapplication.data.remote.dto.RegisterRequestDto
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AuthApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: AuthApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(Gson()))
            .build()
            .create(AuthApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `registration uses exact endpoint and contract`() = kotlinx.coroutines.test.runTest {
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "id": 1,
                      "name": "Test Customer",
                      "phone": "9876543210",
                      "email": "customer@example.com",
                      "role": "USER",
                      "createdAt": "2026-07-30T20:30:00"
                    }
                    """.trimIndent(),
                ),
        )

        val response = api.register(
            RegisterRequestDto(
                name = "Test Customer",
                phone = "9876543210",
                email = "customer@example.com",
                password = "secret123",
            ),
        )
        val request = server.takeRequest()
        val json = JsonParser.parseString(request.body.readUtf8()).asJsonObject

        assertEquals("POST", request.method)
        assertEquals("/api/users", request.path)
        assertEquals(setOf("name", "phone", "email", "password"), json.keySet())
        assertEquals("USER", response.body()?.role)
    }

    @Test
    fun `login uses exact endpoint and maps token`() = kotlinx.coroutines.test.runTest {
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""{"token":"signed-jwt-token"}"""),
        )

        val response = api.login(
            LoginRequestDto(
                email = "customer@example.com",
                password = "secret123",
            ),
        )
        val request = server.takeRequest()
        val json = JsonParser.parseString(request.body.readUtf8()).asJsonObject

        assertEquals("POST", request.method)
        assertEquals("/api/auth/login", request.path)
        assertEquals(setOf("email", "password"), json.keySet())
        assertEquals("signed-jwt-token", response.body()?.token)
        assertTrue(response.isSuccessful)
    }
}
