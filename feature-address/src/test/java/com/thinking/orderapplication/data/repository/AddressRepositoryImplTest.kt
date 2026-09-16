package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.AddressApi
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.AddressInput
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AddressRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: AddressRepositoryImpl
    private lateinit var accountStateRegistry: AccountScopedStateRegistry

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val gson = Gson()
        val api = Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(gson)).build()
            .create(AddressApi::class.java)
        accountStateRegistry = AccountScopedStateRegistry()
        repository = AddressRepositoryImpl(api, gson, accountStateRegistry)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `list empty create update default and delete refresh authoritative StateFlow`() = runTest {
        server.enqueue(json("[]"))
        assertEquals(emptyList<Any>(), (repository.getAddresses() as ApiResult.Success).data)

        server.enqueue(json("[$ADDRESS_JSON]"))
        assertEquals(3L, (repository.getAddresses() as ApiResult.Success).data.single().id)

        server.enqueue(json(ADDRESS_JSON).setResponseCode(201))
        server.enqueue(json("[$ADDRESS_JSON]"))
        assertEquals(3L, (repository.createAddress(input()) as ApiResult.Success).data.id)

        server.enqueue(json(ADDRESS_JSON))
        server.enqueue(json("[$ADDRESS_JSON]"))
        assertEquals("HOME", (repository.updateAddress(3, input()) as ApiResult.Success).data.type)

        server.enqueue(json(ADDRESS_JSON))
        server.enqueue(json("[$ADDRESS_JSON]"))
        assertTrue((repository.setDefault(3) as ApiResult.Success).data.isDefault)

        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(json("[]"))
        repository.deleteAddress(3)
        assertEquals(emptyList<Any>(), repository.addresses.value)
    }

    @Test fun `account switch clears cached addresses immediately`() = runTest {
        server.enqueue(json("[$ADDRESS_JSON]"))
        repository.getAddresses()
        assertEquals(1, repository.addresses.value.size)

        accountStateRegistry.clearForAccountSwitch()

        assertTrue(repository.addresses.value.isEmpty())
    }

    @Test
    fun `validation ownership authentication network and malformed responses are safe`() = runTest {
        server.enqueue(error(400, "Full name is required"))
        assertEquals("Full name is required", (repository.createAddress(input()) as ApiResult.Error).message)

        server.enqueue(error(404, "Address not found"))
        assertEquals(404, (repository.getAddress(99) as ApiResult.Error).statusCode)

        server.enqueue(error(401, "Unauthorized"))
        assertEquals(401, (repository.getAddress(3) as ApiResult.Error).statusCode)

        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertEquals(
            "Unable to reach the server. Check your connection and try again.",
            (repository.getAddresses() as ApiResult.Error).message,
        )

        server.enqueue(json("{\"id\":\"bad\"}"))
        assertEquals(
            "Something went wrong. Please try again.",
            (repository.getAddress(3) as ApiResult.Error).message,
        )
    }

    @Test
    fun `failed mutations preserve confirmed StateFlow`() = runTest {
        server.enqueue(json("[$ADDRESS_JSON]"))
        repository.getAddresses()
        val confirmed = repository.addresses.value

        server.enqueue(error(500, "Create failed"))
        assertTrue(repository.createAddress(input()) is ApiResult.Error)
        server.enqueue(error(500, "Update failed"))
        assertTrue(repository.updateAddress(3, input()) is ApiResult.Error)
        server.enqueue(error(500, "Delete failed"))
        assertTrue(repository.deleteAddress(3) is ApiResult.Error)

        assertEquals(confirmed, repository.addresses.value)
    }

    private fun input() = AddressInput("Amit", "9999999999", "Street", null, "Pune", "MH", "411001", "India", "HOME", true)
    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)
    private fun error(code: Int, message: String) = MockResponse().setResponseCode(code)
        .setHeader("Content-Type", "application/json")
        .setBody("""{"message":"$message","status":$code,"timestamp":"2026-07-31T10:00:00"}""")

    private companion object {
        const val ADDRESS_JSON = """{"id":3,"fullName":"Amit","phone":"9999999999","addressLine1":"Street","addressLine2":null,"city":"Pune","state":"MH","postalCode":"411001","country":"India","type":"HOME","defaultAddress":true,"createdAt":"2026-07-30T10:00:00","updatedAt":"2026-07-31T10:00:00"}"""
    }
}
