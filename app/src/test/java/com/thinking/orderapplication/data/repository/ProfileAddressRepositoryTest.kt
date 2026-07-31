package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.*
import com.thinking.orderapplication.data.remote.dto.AddressRequestDto
import com.thinking.orderapplication.ui.common.ApiResult
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.*
import org.junit.*
import org.junit.Assert.assertEquals
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ProfileAddressRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var profile: ProfileRepositoryImpl
    private lateinit var addresses: AddressRepositoryImpl

    @Before fun setUp() { server = MockWebServer(); server.start(); val gson = Gson(); val retrofit = Retrofit.Builder().baseUrl(server.url("/")).addConverterFactory(GsonConverterFactory.create(gson)).build(); profile = ProfileRepositoryImpl(retrofit.create(ProfileApi::class.java), gson); addresses = AddressRepositoryImpl(retrofit.create(AddressApi::class.java), gson) }
    @After fun tearDown() = server.shutdown()

    @Test fun `profile load update conflict validation auth and network map safely`() = runTest {
        server.enqueue(json(ProfileAddressApiTest.PROFILE_JSON)); val loaded = profile.getProfile() as ApiResult.Success; assertEquals("Amit", loaded.data.name); assertEquals(loaded.data, profile.profile.value)
        server.enqueue(json(ProfileAddressApiTest.PROFILE_JSON)); val updated = profile.updateProfile("Amit", "a@b.com", "9999999999") as ApiResult.Success; assertEquals("a@b.com", updated.data.email)
        listOf(400 to "Invalid phone number", 409 to "Email is already in use", 401 to "Unauthorized").forEach { server.enqueue(error(it.first, it.second)); val result = profile.updateProfile("A", "x@y.com", "1234567") as ApiResult.Error; assertEquals(it.first, result.statusCode); assertEquals(it.second, result.message) }
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START)); assertEquals("Unable to reach the server. Check your connection and try again.", (profile.getProfile() as ApiResult.Error).message)
    }

    @Test fun `address list empty create update default delete and ownership errors`() = runTest {
        server.enqueue(json("[]")); assertEquals(emptyList<Any>(), (addresses.getAddresses() as ApiResult.Success).data)
        server.enqueue(json("[${ProfileAddressApiTest.ADDRESS_JSON}]")); assertEquals(3L, (addresses.getAddresses() as ApiResult.Success).data.single().id)
        server.enqueue(json(ProfileAddressApiTest.ADDRESS_JSON).setResponseCode(201)); server.enqueue(json("[${ProfileAddressApiTest.ADDRESS_JSON}]")); assertEquals(3L, (addresses.createAddress(request()) as ApiResult.Success).data.id)
        server.enqueue(json(ProfileAddressApiTest.ADDRESS_JSON)); server.enqueue(json("[${ProfileAddressApiTest.ADDRESS_JSON}]")); assertEquals("HOME", (addresses.updateAddress(3, request()) as ApiResult.Success).data.type)
        server.enqueue(json(ProfileAddressApiTest.ADDRESS_JSON)); server.enqueue(json("[${ProfileAddressApiTest.ADDRESS_JSON}]")); Assert.assertTrue((addresses.setDefault(3) as ApiResult.Success).data.isDefault)
        server.enqueue(MockResponse().setResponseCode(204)); server.enqueue(json("[]")); addresses.deleteAddress(3); assertEquals(emptyList<Any>(), addresses.addresses.value)
        listOf(404 to "Address not found", 403 to "Access Denied").forEach { server.enqueue(error(it.first, it.second)); val result = addresses.getAddress(99) as ApiResult.Error; assertEquals(it.first, result.statusCode) }
    }

    @Test fun `address validation network and malformed responses are safe`() = runTest {
        server.enqueue(error(400, "Full name is required")); assertEquals("Full name is required", (addresses.createAddress(request()) as ApiResult.Error).message)
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START)); assertEquals("Unable to reach the server. Check your connection and try again.", (addresses.getAddresses() as ApiResult.Error).message)
        server.enqueue(json("{\"id\":\"bad\"}")); assertEquals("Something went wrong. Please try again.", (addresses.getAddress(3) as ApiResult.Error).message)
    }

    private fun request() = AddressRequestDto("Amit", "9999999999", "Street", null, "Pune", "MH", "411001", "India", "HOME", true)
    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)
    private fun error(code: Int, message: String) = MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody("""{"message":"$message","status":$code,"timestamp":"2026-07-31T10:00:00"}""")
}
