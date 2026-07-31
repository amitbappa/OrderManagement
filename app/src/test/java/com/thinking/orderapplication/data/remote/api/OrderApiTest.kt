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
import com.thinking.orderapplication.data.remote.dto.CheckoutRequestDto

class OrderApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: OrderApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(Gson()))
            .build()
            .create(OrderApi::class.java)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `checkout uses exact endpoint with address body`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(ORDER_JSON),
            )

            val response = api.checkout(CheckoutRequestDto(3))
            val request = server.takeRequest()

            assertEquals("POST", request.method)
            assertEquals("/api/cart/checkout", request.path)
            assertEquals("{\"addressId\":3}", request.body.readUtf8())
            assertEquals("ORD-123", response.body()?.orderNumber)
        }

    @Test
    fun `history uses exact pageable endpoint and sort`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse(ORDER_PAGE_JSON))

            val response = api.getMyOrders(1, 20, "createdAt,desc")
            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals(
                "/api/orders/my?page=1&size=20&sort=createdAt%2Cdesc",
                request.path,
            )
            assertEquals(7L, response.body()?.content?.single()?.id)
        }

    @Test
    fun `details uses order ID path`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse(ORDER_JSON))

        val response = api.getOrderDetails(7)
        val request = server.takeRequest()

        assertEquals("GET", request.method)
        assertEquals("/api/orders/7", request.path)
        assertEquals("Keyboard", response.body()?.items?.single()?.productName)
    }

    private fun jsonResponse(body: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    companion object {
        const val ORDER_JSON = """
            {
              "id": 7,
              "orderNumber": "ORD-123",
              "status": "CREATED",
              "totalAmount": 40.00,
              "createdAt": "2026-07-30T20:30:00",
              "items": [{
                "productName": "Keyboard",
                "quantity": 2,
                "price": 20.00
              }]
            }
        """

        const val ORDER_PAGE_JSON = """
            {
              "content": [{
                "id": 7,
                "orderNumber": "ORD-123",
                "status": "CREATED",
                "totalAmount": 40.00,
                "createdAt": "2026-07-30T20:30:00"
              }],
              "number": 1,
              "totalPages": 3,
              "totalElements": 41,
              "last": false
            }
        """
    }
}
