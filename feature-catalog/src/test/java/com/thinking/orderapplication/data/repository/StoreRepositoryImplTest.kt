package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.StoreApi
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll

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

    @Test fun `only explicit merchant currency is reported to search`() = kotlinx.coroutines.test.runTest {
        val explicit = STORE.replaceFirst("{", """{"currency":"EUR",""")
        server.enqueue(json(200, "[$STORE,$explicit]"))
        val result = repository.getStores(OrderChannel.MARKET) as ApiResult.Success
        assertEquals(listOf(null, "EUR"), result.data.map { it.reportedCurrency })
        assertEquals(listOf("INR", "EUR"), result.data.map { it.currency })
    }

    @Test fun `store list success maps domain`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json(200, "[$STORE]"))
        val result = repository.getStores(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success
        assertEquals(StoreType.MARKET, result.data.single().type)
        assertEquals(false, result.data.single().availability?.available)
        assertEquals("2026-09-14T03:30:00Z", result.data.single().availability?.nextOpenAt)
    }

    @Test fun `concurrent Food and Market store reads keep independent query channels`() =
        kotlinx.coroutines.test.runTest {
            repeat(2) { server.enqueue(json(200, "[]")) }

            listOf(
                async { repository.getStores(OrderChannel.FOOD) },
                async { repository.getStores(OrderChannel.MARKET) },
            ).awaitAll()

            assertEquals(
                setOf("/api/stores?channel=FOOD", "/api/stores?channel=MARKET"),
                setOf(server.takeRequest().path, server.takeRequest().path),
            )
        }

    @Test fun `category list uses backend response`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json(200, """[{"id":4,"storeId":1,"storeName":"Market","orderChannel":"MARKET","name":"Fruit","description":null,"imageUrl":null,"displayOrder":1,"active":true,"createdAt":null,"updatedAt":null}]"""))
        val result = repository.getCategories(1, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success
        assertEquals("Fruit", result.data.single().name)
    }

    @Test fun `store failure preserves readable backend message`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json(404, """{"message":"Store not found","status":404,"timestamp":"2026-08-01T00:00:00"}"""))
        val result = repository.getStore(99, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error
        assertEquals("Store not found", result.message)
    }

    @Test fun `repository does not expose a Store from another channel`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json(200, "[$STORE]".replace("MARKET", "FOOD")))

        val result = repository.getStores(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success

        assertEquals(emptyList<com.thinking.orderapplication.domain.model.Store>(), result.data)
    }

    @Test fun `market accepts all market Store types and rejects Restaurant`() = kotlinx.coroutines.test.runTest {
        for (type in listOf("MARKET", "GROCERY", "MEAT_SHOP", "FISH_MARKET")) {
            server.enqueue(json(200, STORE.replace("\"type\":\"MARKET\"", "\"type\":\"$type\"")))
            assertEquals(type, (repository.getStore(1, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success).data.type.name)
        }
        server.enqueue(json(200, STORE.replace("MARKET", "RESTAURANT")))
        assertEquals(404, (repository.getStore(1, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error).statusCode)
    }

    @Test fun `food accepts Restaurant and rejects every market Store type`() = kotlinx.coroutines.test.runTest {
        val food = StoreRepositoryImpl(api(), Gson())
        server.enqueue(json(200, STORE.replace("MARKET", "RESTAURANT")))
        assertEquals(StoreType.RESTAURANT, (food.getStore(1, com.thinking.orderapplication.config.OrderChannel.FOOD) as ApiResult.Success).data.type)
        for (type in listOf("MARKET", "GROCERY", "MEAT_SHOP", "FISH_MARKET")) {
            server.enqueue(json(200, STORE.replace("\"type\":\"MARKET\"", "\"type\":\"$type\"")))
            assertEquals(404, (food.getStore(1, com.thinking.orderapplication.config.OrderChannel.FOOD) as ApiResult.Error).statusCode)
        }
    }

    @Test fun `unresolved category ownership is rejected`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json(200, """[{"id":4,"storeId":1,"storeName":"Market","name":"Fruit","description":null,"imageUrl":null,"displayOrder":1,"active":true,"createdAt":null,"updatedAt":null}]"""))
        assertEquals(404, (repository.getCategories(1, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error).statusCode)
    }

    @Test fun `food listing sends immutable FOOD channel`() = kotlinx.coroutines.test.runTest {
        val food = StoreRepositoryImpl(api(), Gson())
        val restaurant = STORE
            .replace("\"type\":\"MARKET\"", "\"type\":\"RESTAURANT\"")
            .replace("\"orderChannel\":\"MARKET\"", "\"orderChannel\":\"FOOD\"")
        server.enqueue(json(200, "[$restaurant]"))

        val result = food.getStores(com.thinking.orderapplication.config.OrderChannel.FOOD) as ApiResult.Success

        assertEquals(StoreType.RESTAURANT, result.data.single().type)
        assertEquals("/api/stores?channel=FOOD", server.takeRequest().path)
    }

    @Test fun `authentication failure remains a repository error`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json(401, """{"message":"Session expired","status":401}"""))

        val result = repository.getStores(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error

        assertEquals(401, result.statusCode)
        assertEquals("Session expired", result.message)
    }

    @Test fun `unknown Store type is rejected by detail isolation`() = kotlinx.coroutines.test.runTest {
        server.enqueue(json(200, STORE.replace("\"type\":\"MARKET\"", "\"type\":\"FUTURE_STORE\"")))

        val result = repository.getStore(1, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error

        assertEquals(404, result.statusCode)
    }

    private fun api() = Retrofit.Builder().baseUrl(server.url("/"))
        .addConverterFactory(GsonConverterFactory.create()).build().create(StoreApi::class.java)

    @Test fun `channel menu sections preserve IDs and reject foreign or unresolved channels`() = kotlinx.coroutines.test.runTest {
        val category = """{"id":81,"storeId":15,"storeName":"Restaurant","orderChannel":"FOOD","name":"Pizza","displayOrder":1,"active":true}"""
        server.enqueue(json(200, "[$category]"))
        val mapped = (repository.getChannelCategories(OrderChannel.FOOD) as ApiResult.Success).data.single()
        assertEquals(81L, mapped.id)
        assertEquals(15L, mapped.storeId)
        assertEquals("/api/categories?channel=FOOD", server.takeRequest().path)
        for (channel in listOf("MARKET", "UNKNOWN")) {
            server.enqueue(json(200, "[$category]".replace("FOOD", channel)))
            assertEquals(404, (repository.getChannelCategories(OrderChannel.FOOD) as ApiResult.Error).statusCode)
        }
    }

    private fun json(status: Int, body: String) = MockResponse().setResponseCode(status).setHeader("Content-Type", "application/json").setBody(body)
    private companion object {
        const val STORE = """{"id":1,"code":"M","name":"Market","type":"MARKET","orderChannel":"MARKET","description":null,"imageUrl":null,"active":true,"acceptingOrders":true,"minimumOrderAmount":0,"deliveryFee":0,"handlingFee":0,"estimatedPreparationMinutes":10,"createdAt":null,"updatedAt":null,"timeZone":"Asia/Kolkata","availability":{"available":false,"reason":"OUTSIDE_BUSINESS_HOURS","timeZone":"Asia/Kolkata","currentLocalDateTime":"2026-09-13T23:00:00","currentDayHours":[],"closesAt":null,"nextOpenAt":"2026-09-14T03:30:00Z","temporaryUnavailableUntil":null,"customerMessage":"Store is closed"}}"""
    }
}
