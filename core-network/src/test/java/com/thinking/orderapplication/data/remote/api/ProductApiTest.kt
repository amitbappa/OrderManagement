package com.thinking.orderapplication.data.remote.api

import com.google.gson.Gson
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ProductApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: ProductApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(Gson()))
            .build()
            .create(ProductApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `product list uses exact endpoint without query parameters`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse("[$PRODUCT_JSON]"))

            val response = api.getProducts("MARKET")
            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals("/api/products?channel=MARKET", request.path)
            assertEquals(1, response.body()?.size)
            assertEquals("Keyboard", response.body()?.single()?.name)
        }

    @Test
    fun `product details uses exact ID endpoint and response`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse(PRODUCT_JSON))

            val response = api.getProduct(10, "MARKET")
            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals("/api/products/10?channel=MARKET", request.path)
            assertEquals(10L, response.body()?.id)
            assertTrue(response.body()?.active == true)
        }

    @Test
    fun `store catalog parses stable Spring page fields and category query`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse("""{"content":[$PRODUCT_JSON],"number":1,"size":20,"totalElements":21,"totalPages":2,"first":false,"last":true,"empty":false,"pageable":{"ignored":true},"sort":{"ignored":true}}"""))

            val response = api.getStoreProducts(storeId = 3, channel = "MARKET", categoryId = 8, page = 1)
            val request = server.takeRequest()

            assertEquals("/api/stores/3/products?channel=MARKET&categoryId=8&page=1&size=20", request.path)
            assertEquals(1, response.body()?.number)
            assertEquals(21L, response.body()?.totalElements)
            assertTrue(response.body()?.last == true)
        }

    private fun jsonResponse(body: String): MockResponse = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(body)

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
