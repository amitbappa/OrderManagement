package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.StoreApi
import com.thinking.orderapplication.data.remote.api.ProductApi
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.config.FixedAppConfiguration
import com.thinking.orderapplication.config.OrderChannel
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

class ProductRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: ProductRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val gson = Gson()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ProductApi::class.java)
        repository = ProductRepositoryImpl(api, gson, storeApi())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `successful product list maps domain products`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse("[$PRODUCT_JSON]"))

        val result = repository.getProducts(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success

        assertEquals(1, result.data.size)
        assertEquals("Keyboard", result.data.single().name)
    }

    @Test
    fun `empty product list is successful`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse("[]"))

        val result = repository.getProducts(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success

        assertTrue(result.data.isEmpty())
    }

    @Test
    fun `product list API error uses backend message`() = kotlinx.coroutines.test.runTest {
        server.enqueue(errorResponse(500, "Something went wrong"))

        val result = repository.getProducts(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error

        assertEquals(500, result.statusCode)
        assertEquals("Something went wrong", result.message)
    }

    @Test
    fun `product list network error is safe`() = kotlinx.coroutines.test.runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        val result = repository.getProducts(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error

        assertEquals(
            "Unable to reach the server. Check your connection and try again.",
            result.message,
        )
    }

    @Test
    fun `successful product details maps product`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse(PRODUCT_JSON))

        val result = repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success

        assertEquals(10L, result.data.id)
        assertEquals("4999.00", result.data.price.toPlainString())
    }

    @Test
    fun `product not found response is handled`() = kotlinx.coroutines.test.runTest {
        server.enqueue(errorResponse(404, "Product not found"))

        val result = repository.getProduct(404, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error

        assertEquals(404, result.statusCode)
        assertEquals("Product not found", result.message)
    }

    @Test
    fun `product details generic backend error is handled`() = kotlinx.coroutines.test.runTest {
        server.enqueue(errorResponse(500, "Something went wrong"))

        val result = repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error

        assertEquals(500, result.statusCode)
        assertEquals("Something went wrong", result.message)
    }

    @Test
    fun `store catalog maps page content and metadata`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse("""{"content":[$PRODUCT_JSON],"number":0,"size":20,"totalElements":1,"totalPages":1,"first":true,"last":true,"empty":false}"""))

        val result = repository.getStoreProducts(1, OrderChannel.MARKET, 2) as ApiResult.Success

        assertEquals("Keyboard", result.data.products.single().name)
        assertEquals(1L, result.data.totalElements)
        assertTrue(result.data.last)
    }

    @Test
    fun `wrong and unresolved Product ownership is rejected`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse(PRODUCT_JSON.replace("MARKET", "FOOD")))
        assertEquals(404, (repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error).statusCode)
        server.enqueue(jsonResponse(PRODUCT_JSON.replace(",\"orderChannel\": \"MARKET\"", "")))
        assertEquals(404, (repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error).statusCode)
    }

    @Test
    fun `food accepts food Product and rejects market Product`() = kotlinx.coroutines.test.runTest {
        val food = ProductRepositoryImpl(api(), Gson(), storeApi())
        server.enqueue(jsonResponse(PRODUCT_JSON.replace("MARKET", "FOOD")))
        assertEquals(10L, (food.getProduct(10, OrderChannel.FOOD) as ApiResult.Success).data.id)
        server.enqueue(jsonResponse(PRODUCT_JSON))
        assertEquals(404, (food.getProduct(10, OrderChannel.FOOD) as ApiResult.Error).statusCode)
    }

    @Test
    fun `wrong channel store catalog is rejected defensively`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse("""{"content":[${PRODUCT_JSON.replace("MARKET", "FOOD")}],"number":0,"size":20,"totalElements":1,"totalPages":1,"first":true,"last":true,"empty":false}"""))
        assertEquals(404, (repository.getStoreProducts(1, com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error).statusCode)
    }

    @Test
    fun `detail currency comes from exact merchant in two currencies regardless of device locale`() = kotlinx.coroutines.test.runTest {
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.US)
            for (code in listOf("INR", "EUR")) {
                server.enqueue(jsonResponse(productWithStore()))
                server.enqueue(jsonResponse("""{"id":1,"orderChannel":"MARKET","currency":"$code"}"""))
                val result = repository.getProduct(10, OrderChannel.MARKET) as ApiResult.Success
                assertEquals(code, result.data.currency)
                assertEquals(code, result.data.variants.single().currency)
                assertEquals("4999.00", result.data.price.toPlainString())
                assertEquals("12.30", result.data.variants.single().price.toPlainString())
                assertEquals("/api/products/10?channel=MARKET", server.takeRequest().path)
                assertEquals("/api/stores/1?channel=MARKET", server.takeRequest().path)
            }
        } finally { java.util.Locale.setDefault(previous) }
    }

    @Test
    fun `missing failed invalid or foreign merchant currency never falls back to device denomination`() = kotlinx.coroutines.test.runTest {
        for (merchant in listOf(
            """{"id":2,"orderChannel":"MARKET","currency":"USD"}""",
            """{"id":1,"orderChannel":"FOOD","currency":"USD"}""",
            """{"id":1,"orderChannel":"MARKET"}""",
            """{"id":1,"orderChannel":"MARKET","currency":"bogus"}""",
        )) {
            server.enqueue(jsonResponse(productWithStore())); server.enqueue(jsonResponse(merchant))
            val product = (repository.getProduct(10, OrderChannel.MARKET) as ApiResult.Success).data
            org.junit.Assert.assertNull(product.currency)
            org.junit.Assert.assertNull(product.variants.single().currency)
            assertEquals("1 piece — 12.30", product.variants.single().selectionLabel)
        }
        server.enqueue(jsonResponse(productWithStore())); server.enqueue(errorResponse(503, "Unavailable"))
        org.junit.Assert.assertNull((repository.getProduct(10, OrderChannel.MARKET) as ApiResult.Success).data.currency)
    }

    private fun productWithStore(): String {
        val json = Gson().fromJson(PRODUCT_JSON, com.google.gson.JsonObject::class.java)
        json.addProperty("storeId", 1)
        json.add("variants", Gson().fromJson("""[{"id":20,"productId":10,"name":"Default","sku":"QA","quantityValue":1,"unitType":"PIECE","price":12.30,"stock":5,"defaultVariant":true,"active":true,"available":true}]""", com.google.gson.JsonArray::class.java))
        return json.toString()
    }

    private fun storeApi() = Retrofit.Builder().baseUrl(server.url("/"))
        .addConverterFactory(GsonConverterFactory.create()).build().create(StoreApi::class.java)

    private fun api() = Retrofit.Builder().baseUrl(server.url("/"))
        .addConverterFactory(GsonConverterFactory.create()).build().create(ProductApi::class.java)

    private fun jsonResponse(body: String): MockResponse = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    private fun errorResponse(status: Int, message: String): MockResponse = MockResponse()
        .setResponseCode(status)
        .setHeader("Content-Type", "application/json")
        .setBody(
            """
            {
              "message": "$message",
              "status": $status,
              "timestamp": "2026-07-30T20:30:00"
            }
            """.trimIndent(),
        )

    private companion object {
        val PRODUCT_JSON = """
            {
              "id": 10,
              "name": "Keyboard",
              "description": "Wireless mechanical keyboard",
              "price": 4999.00,
              "stock": 20,
              "createdAt": "2026-07-30T20:30:00",
              "updatedAt": "2026-07-30T20:30:00",
              "active": true
              ,"orderChannel": "MARKET"
            }
        """.trimIndent()
    }
}
