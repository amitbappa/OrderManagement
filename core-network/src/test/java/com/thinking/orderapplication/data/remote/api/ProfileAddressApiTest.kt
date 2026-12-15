package com.thinking.orderapplication.data.remote.api

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.dto.AddressRequestDto
import com.thinking.orderapplication.data.remote.dto.UpdateProfileRequestDto
import com.thinking.orderapplication.domain.auth.SessionGeneration
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.*
import org.junit.Assert.assertEquals
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ProfileAddressApiTest {
    private lateinit var server: MockWebServer
    private lateinit var profileApi: ProfileApi
    private lateinit var addressApi: AddressApi

    private val generation = SessionGeneration("address-session")

    @Before fun setUp() {
        server = MockWebServer()
        server.start()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            if (request.url.encodedPath.startsWith("/api/addresses")) {
                assertEquals(generation, request.tag(SessionGeneration::class.java))
            }
            chain.proceed(request)
        }.build()
        val retrofit = Retrofit.Builder().baseUrl(server.url("/")).client(client)
            .addConverterFactory(GsonConverterFactory.create(Gson())).build()
        profileApi = retrofit.create(ProfileApi::class.java)
        addressApi = retrofit.create(AddressApi::class.java)
    }
    @After fun tearDown() = server.shutdown()

    @Test fun `profile get and update use exact contracts`() = runTest {
        repeat(2) { server.enqueue(json(PROFILE_JSON)) }
        profileApi.getProfile(); val getRequest = server.takeRequest(); assertEquals("GET", getRequest.method); assertEquals("/api/profile", getRequest.path)
        profileApi.updateProfile(UpdateProfileRequestDto("Amit", "a@b.com", "+91 9999999999")); val request = server.takeRequest(); assertEquals("PUT", request.method); assertEquals("/api/profile", request.path); assertEquals("{\"name\":\"Amit\",\"email\":\"a@b.com\",\"phone\":\"+91 9999999999\"}", request.body.readUtf8())
    }

    @Test fun `address endpoints use IDs bodies and no invented fields`() = runTest {
        server.enqueue(json("[$ADDRESS_JSON]")); addressApi.getAddresses(generation); var r = server.takeRequest(); assertEquals("GET", r.method); assertEquals("/api/addresses", r.path)
        server.enqueue(json(ADDRESS_JSON))
        addressApi.getAddress(3, generation)
        r = server.takeRequest()
        assertEquals("GET", r.method)
        assertEquals("/api/addresses/3", r.path)
        server.enqueue(json(ADDRESS_JSON).setResponseCode(201)); addressApi.createAddress(request(), generation); r = server.takeRequest(); assertEquals("POST", r.method); assertEquals("/api/addresses", r.path)
        server.enqueue(json(ADDRESS_JSON)); addressApi.updateAddress(3, request(), generation); r = server.takeRequest(); assertEquals("PUT", r.method); assertEquals("/api/addresses/3", r.path)
        server.enqueue(json(ADDRESS_JSON)); addressApi.setDefault(3, generation); assertEquals("/api/addresses/3/default", server.takeRequest().path)
        server.enqueue(MockResponse().setResponseCode(204)); addressApi.deleteAddress(3, generation); r = server.takeRequest(); assertEquals("DELETE", r.method); assertEquals("/api/addresses/3", r.path)
    }

    @Test fun `address coordinates round trip through API contract`() = runTest {
        server.enqueue(json(ADDRESS_JSON.replace("\"createdAt\"", "\"latitude\":12.9715987,\"longitude\":77.594566,\"createdAt\"")).setResponseCode(201))
        val response = addressApi.createAddress(request().copy(latitude = 12.9715987, longitude = 77.594566), generation)
        val requestBody = server.takeRequest().body.readUtf8()
        org.junit.Assert.assertTrue(requestBody.contains("\"latitude\":12.9715987"))
        org.junit.Assert.assertTrue(requestBody.contains("\"longitude\":77.594566"))
        assertEquals(12.9715987, response.body()?.latitude)
        assertEquals(77.594566, response.body()?.longitude)
    }

    private fun request() = AddressRequestDto("Amit", "9999999999", "Street", null, "Pune", "MH", "411001", "India", "HOME", true)
    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)

    companion object {
        const val PROFILE_JSON = """{"id":2,"name":"Amit","email":"a@b.com","phone":"9999999999","role":"USER","createdAt":"2026-07-30T10:00:00","updatedAt":"2026-07-31T10:00:00"}"""
        const val ADDRESS_JSON = """{"id":3,"fullName":"Amit","phone":"9999999999","addressLine1":"Street","addressLine2":null,"city":"Pune","state":"MH","postalCode":"411001","country":"India","type":"HOME","defaultAddress":true,"createdAt":"2026-07-30T10:00:00","updatedAt":"2026-07-31T10:00:00"}"""
    }
}
