package com.thinking.orderapplication.data.remote.api

import com.google.gson.Gson
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class StoreApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: StoreApi

    @Before fun setUp() {
        server = MockWebServer().also { it.start() }
        api = Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(Gson())).build().create(StoreApi::class.java)
    }
    @After fun tearDown() = server.shutdown()

    @Test fun `store and category endpoints use stable IDs`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json("[$STORE]"))
        server.enqueue(json("[]"))
        assertEquals("Market", api.getStores("MARKET").body()?.single()?.name)
        assertEquals("/api/stores?channel=MARKET", server.takeRequest().path)
        api.getCategories(7, "MARKET")
        assertEquals("/api/stores/7/categories?channel=MARKET", server.takeRequest().path)
    }

    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)

    @Test fun `channel categories use existing public endpoint and preserve merchant ownership`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json("""[{"id":91,"storeId":7,"storeName":"Restaurant","orderChannel":"FOOD","name":"Pizza","displayOrder":1,"active":true}]"""))
        val category = api.getChannelCategories("FOOD").body()!!.single()
        assertEquals("/api/categories?channel=FOOD", server.takeRequest().path)
        assertEquals(91L, category.id)
        assertEquals(7L, category.storeId)
        assertEquals("Pizza", category.name)
    }
    private companion object {
        const val STORE = """{"id":7,"code":"MARKET","name":"Market","type":"MARKET","description":null,"imageUrl":null,"active":true,"acceptingOrders":true,"minimumOrderAmount":0,"deliveryFee":0,"handlingFee":0,"estimatedPreparationMinutes":10,"createdAt":"2026-08-01T00:00:00","updatedAt":"2026-08-01T00:00:00"}"""
    }
}
