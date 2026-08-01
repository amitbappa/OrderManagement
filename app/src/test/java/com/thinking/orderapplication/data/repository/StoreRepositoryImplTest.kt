package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.StoreApi
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.ui.common.ApiResult
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class StoreRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: StoreRepositoryImpl

    @Before fun setUp() {
        server = MockWebServer().also { it.start() }
        val gson = Gson()
        val api = Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(gson)).build().create(StoreApi::class.java)
        repository = StoreRepositoryImpl(api, gson)
    }
    @After fun tearDown() = server.shutdown()

    @Test fun `store list success maps domain`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json(200, "[$STORE]"))
        val result = repository.getStores() as ApiResult.Success
        assertEquals(StoreType.MARKET, result.data.single().type)
    }

    @Test fun `category list uses backend response`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json(200, """[{"id":4,"storeId":1,"storeName":"Market","name":"Fruit","description":null,"imageUrl":null,"displayOrder":1,"active":true,"createdAt":null,"updatedAt":null}]"""))
        val result = repository.getCategories(1) as ApiResult.Success
        assertEquals("Fruit", result.data.single().name)
    }

    @Test fun `store failure preserves readable backend message`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json(404, """{"message":"Store not found","status":404,"timestamp":"2026-08-01T00:00:00"}"""))
        val result = repository.getStore(99) as ApiResult.Error
        assertEquals("Store not found", result.message)
    }

    @Test fun `repository does not expose a Store from another channel`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json(200, "[$STORE]".replace("MARKET", "FOOD")))

        val result = repository.getStores() as ApiResult.Success

        assertEquals(emptyList<com.thinking.orderapplication.domain.model.Store>(), result.data)
    }

    private fun json(status: Int, body: String) = MockResponse().setResponseCode(status).setHeader("Content-Type", "application/json").setBody(body)
    private companion object {
        const val STORE = """{"id":1,"code":"M","name":"Market","type":"MARKET","orderChannel":"MARKET","description":null,"imageUrl":null,"active":true,"acceptingOrders":true,"minimumOrderAmount":0,"deliveryFee":0,"handlingFee":0,"estimatedPreparationMinutes":10,"createdAt":null,"updatedAt":null}"""
    }
}
