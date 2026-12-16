package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.domain.auth.SessionGeneration
import java.util.concurrent.LinkedBlockingQueue
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import com.thinking.orderapplication.data.remote.api.OrderApi
import com.thinking.orderapplication.domain.common.ApiResult
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.math.BigDecimal
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.PaymentMethod

class OrderRepositoryImplTest {
    private val tags = LinkedBlockingQueue<Pair<String, SessionGeneration?>>()
    private lateinit var server: MockWebServer
    private lateinit var repository: OrderRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val gson = Gson()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                tags.add(request.url.encodedPath to request.tag(SessionGeneration::class.java))
                chain.proceed(request)
            }.build())
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(OrderApi::class.java)
        repository = OrderRepositoryImpl(api, gson)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `checkout and payment ownership requests forward their initiating session`() =
        kotlinx.coroutines.test.runTest {
            val generation = SessionGeneration("fixture-session")
            repeat(3) { server.enqueue(errorResponse(404, "Fixture response")) }
            withContext(generation) {
                repository.preview(OrderChannel.FOOD, 3)
                repository.checkout(OrderChannel.FOOD, 3)
                repository.getOrderDetails(30, OrderChannel.FOOD)
            }
            assertEquals("/api/checkout/preview" to generation, tags.remove())
            assertEquals("/api/cart/checkout" to generation, tags.remove())
            assertEquals("/api/orders/30" to generation, tags.remove())
        }

    @Test
    fun `successful checkout maps authoritative order response`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse(ORDER_JSON))
            val result = repository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3) as ApiResult.Success
            assertEquals("ORD-123", result.data.orderNumber)
            assertEquals(BigDecimal("40.00"), result.data.totalAmount)
            assertEquals("/api/cart/checkout?channel=MARKET", server.takeRequest().path)
        }

    @Test
    fun `cash on delivery checkout serializes method and maps truthful state`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse(ORDER_JSON.replace(
                "\"items\": [{",
                "\"currency\":\"INR\",\"paymentMethod\":\"CASH_ON_DELIVERY\",\"paymentStatus\":\"PENDING\",\"items\": [{",
            )))

            val result = repository.checkout(
                OrderChannel.MARKET,
                3,
                expectedPayableAmount = BigDecimal("40.00"),
                paymentMethod = PaymentMethod.CASH_ON_DELIVERY,
            ) as ApiResult.Success
            val request = server.takeRequest()

            assertEquals(PaymentMethod.CASH_ON_DELIVERY, result.data.paymentMethod)
            assertEquals(com.thinking.orderapplication.domain.model.PaymentStatus.PENDING, result.data.paymentStatus)
            assertEquals(true, request.body.readUtf8().contains("\"paymentMethod\":\"CASH_ON_DELIVERY\""))
        }

    @Test
    fun `promotion preview and checkout send only code and map authoritative totals`() =
        kotlinx.coroutines.test.runTest {
            val promotion = """
                {"store":{"name":"Green Kitchen","type":"RESTAURANT"},"items":[],"address":null,
                "priceBreakdown":{"itemTotal":600.00,"optionTotal":0,"discountedMerchandiseSubtotal":540.00,"deliveryFee":40.00,"handlingFee":0,"platformFee":10.00,"tax":27.00,"discount":60.00,"payableAmount":617.00},
                "appliedPromotion":{"code":"FOOD10","name":"Food ten","discountType":"PERCENTAGE","percentageValue":10,"fixedAmount":null,"discountAmount":60.00,"currency":"INR"},
                "estimatedPreparationMinutes":20,"availablePaymentMethods":["RAZORPAY","CASH_ON_DELIVERY"]}
            """.trimIndent()
            server.enqueue(jsonResponse(promotion))
            val preview = repository.preview(OrderChannel.FOOD, 3, couponCode = " food10 ") as ApiResult.Success
            val previewRequest = server.takeRequest().body.readUtf8()
            assertEquals(BigDecimal("60.00"), preview.data.priceBreakdown.discount)
            assertEquals(BigDecimal("540.00"), preview.data.priceBreakdown.discountedMerchandiseSubtotal)
            assertEquals(BigDecimal("27.00"), preview.data.priceBreakdown.tax)
            assertEquals(BigDecimal("40.00"), preview.data.priceBreakdown.deliveryFee)
            assertEquals(BigDecimal("10.00"), preview.data.priceBreakdown.platformFee)
            assertEquals(BigDecimal("617.00"), preview.data.priceBreakdown.payableAmount)
            assertEquals("FOOD10", preview.data.appliedPromotion?.code)
            assertEquals(true, previewRequest.contains("\"couponCode\":\"food10\""))
            assertEquals(false, previewRequest.contains("discountAmount"))

            server.enqueue(jsonResponse(ORDER_JSON.replace(
                "\"items\": [{",
                "\"originalSubtotal\":600.00,\"discount\":60.00,\"payableAmount\":540.00,\"appliedPromotion\":{\"code\":\"FOOD10\",\"name\":\"Food ten\",\"discountType\":\"PERCENTAGE\",\"percentageValue\":10,\"discountAmount\":60.00,\"currency\":\"INR\"},\"items\": [{",
            )))
            repository.checkout(OrderChannel.MARKET, 3, expectedPayableAmount = BigDecimal("540.00"), couponCode = "FOOD10")
            val checkoutBody = server.takeRequest().body.readUtf8()
            assertEquals(true, checkoutBody.contains("\"couponCode\":\"FOOD10\""))
            assertEquals(true, checkoutBody.contains("\"expectedPayableAmount\":540.00"))
            assertEquals(false, checkoutBody.contains("discountAmount"))
        }

    @Test
    fun `empty cart checkout maps backend error`() = kotlinx.coroutines.test.runTest {
        server.enqueue(errorResponse(400, "Cart is empty"))
        val result = repository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3) as ApiResult.Error
        assertEquals("Cart is empty", result.message)
    }

    @Test
    fun `out of stock checkout maps conflict`() = kotlinx.coroutines.test.runTest {
        server.enqueue(errorResponse(409, "Not enough stock for Keyboard"))
        val result = repository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3) as ApiResult.Error
        assertEquals(409, result.statusCode)
        assertEquals("Not enough stock for Keyboard", result.message)
    }

    @Test
    fun `inactive product checkout maps backend error`() = kotlinx.coroutines.test.runTest {
        server.enqueue(errorResponse(400, "Keyboard is not available"))
        val result = repository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3) as ApiResult.Error
        assertEquals("Keyboard is not available", result.message)
    }

    @Test
    fun `unauthorized checkout has safe message when body is empty`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(MockResponse().setResponseCode(401))
            val result = repository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3) as ApiResult.Error
            assertEquals("Your session has expired. Please log in again.", result.message)
        }

    @Test
    fun `network checkout failure is safe`() = kotlinx.coroutines.test.runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val result = repository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3) as ApiResult.Error
        assertEquals(
            "Unable to reach the server. Check your connection and try again.",
            result.message,
        )
    }

    @Test
    fun `malformed success response is handled safely`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse("""{"id":"not-a-number"}"""))
        val result = repository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3) as ApiResult.Error
        assertEquals("Something went wrong. Please try again.", result.message)
    }

    @Test
    fun `successful history maps Spring page response`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse(ORDER_PAGE_JSON))

        val result = repository.getMyOrders(com.thinking.orderapplication.config.OrderChannel.MARKET, 1, 20) as ApiResult.Success

        assertEquals(7L, result.data.orders.single().id)
        assertEquals(1, result.data.page)
        assertEquals(41L, result.data.totalElements)
        assertEquals(false, result.data.isLast)
        assertEquals(true, server.takeRequest().path!!.contains("channel=MARKET"))
    }

    @Test
    fun `All Food and Market order lists preserve optional channel semantics`() =
        kotlinx.coroutines.test.runTest {
            repeat(3) { server.enqueue(jsonResponse(ORDER_PAGE_JSON)) }

            repository.getMyOrders(null, 0, 20)
            repository.getMyOrders(OrderChannel.FOOD, 0, 20)
            repository.getMyOrders(OrderChannel.MARKET, 0, 20)

            val paths = List(3) { server.takeRequest().path.orEmpty() }
            assertEquals(false, paths[0].contains("channel="))
            assertEquals(true, paths[1].contains("channel=FOOD"))
            assertEquals(true, paths[2].contains("channel=MARKET"))
        }

    @Test
    fun `explicit response from another channel is rejected`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse(ORDER_JSON.replace("MARKET", "FOOD")))
        val result = repository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3)
        assertEquals(404, (result as ApiResult.Error).statusCode)
        assertEquals("This order is not available in this application.", result.message)
    }

    @Test
    fun `tracking 404 is deliberately generic`() = kotlinx.coroutines.test.runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        val result = repository.getTracking(999) as ApiResult.Error
        assertEquals("Tracking is unavailable for this order.", result.message)
    }

    @Test
    fun `empty history is a successful empty page`() = kotlinx.coroutines.test.runTest {
        server.enqueue(
            jsonResponse(
                """
                {
                  "content": [],
                  "number": 0,
                  "totalPages": 0,
                  "totalElements": 0,
                  "last": true
                }
                """.trimIndent(),
            ),
        )

        val result = repository.getMyOrders(com.thinking.orderapplication.config.OrderChannel.MARKET, 0, 20) as ApiResult.Success

        assertEquals(emptyList<Any>(), result.data.orders)
        assertEquals(true, result.data.isLast)
    }

    @Test
    fun `history API and network failures are safe`() = kotlinx.coroutines.test.runTest {
        server.enqueue(errorResponse(500, "Something went wrong"))
        val apiError = repository.getMyOrders(com.thinking.orderapplication.config.OrderChannel.MARKET, 0, 20) as ApiResult.Error
        assertEquals("Something went wrong", apiError.message)

        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val networkError = repository.getMyOrders(com.thinking.orderapplication.config.OrderChannel.MARKET, 0, 20) as ApiResult.Error
        assertEquals(
            "Unable to reach the server. Check your connection and try again.",
            networkError.message,
        )
    }

    @Test
    fun `successful details maps items and authoritative total`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse(ORDER_JSON))

            val result = repository.getOrderDetails(7) as ApiResult.Success

            assertEquals("Keyboard", result.data.items.single().productName)
            assertEquals(BigDecimal("40.00"), result.data.totalAmount)
        }

    @Test
    fun `details maps immutable financial receipt snapshots`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse(ORDER_JSON.replace(
                "\"items\": [{",
                "\"itemTotal\":600.00,\"optionTotal\":0,\"originalSubtotal\":600.00," +
                    "\"discount\":60.00,\"discountedMerchandiseSubtotal\":540.00," +
                    "\"tax\":27.00,\"taxName\":\"Tax\",\"taxRate\":5.0000," +
                    "\"deliveryFee\":40.00,\"handlingFee\":0,\"platformFee\":10.00," +
                    "\"payableAmount\":617.00,\"receiptNumber\":\"FN-2026-SAFE-123\"," +
                    "\"items\": [{",
            )))

            val result = repository.getOrderDetails(7) as ApiResult.Success

            assertEquals(BigDecimal("540.00"), result.data.priceBreakdown?.discountedMerchandiseSubtotal)
            assertEquals(BigDecimal("27.00"), result.data.priceBreakdown?.tax)
            assertEquals(BigDecimal("10.00"), result.data.priceBreakdown?.platformFee)
            assertEquals(BigDecimal("617.00"), result.data.priceBreakdown?.payableAmount)
            assertEquals(BigDecimal("5.0000"), result.data.taxRate)
            assertEquals("FN-2026-SAFE-123", result.data.receiptNumber)
        }

    @Test
    fun `not found forbidden and unauthorized details preserve status`() =
        kotlinx.coroutines.test.runTest {
            listOf(
                Triple(404, "Order not found", 404),
                Triple(403, "You cannot access this order", 403),
                Triple(401, "Unauthorized", 401),
            ).forEach { (status, message, expected) ->
                server.enqueue(errorResponse(status, message))
                val result = repository.getOrderDetails(999) as ApiResult.Error
                assertEquals(expected, result.statusCode)
                assertEquals(message, result.message)
            }
        }

    @Test
    fun `malformed details response is handled safely`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse("""{"id":"bad"}"""))

            val result = repository.getOrderDetails(7) as ApiResult.Error

            assertEquals("Something went wrong. Please try again.", result.message)
        }

    private fun jsonResponse(body: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    private fun errorResponse(status: Int, message: String) = MockResponse()
        .setResponseCode(status)
        .setHeader("Content-Type", "application/json")
        .setBody(
            """{"message":"$message","status":$status,"timestamp":"2026-07-30T20:30:00"}""",
        )

    private companion object {
        const val ORDER_JSON = """
            {
              "id": 7,
              "orderNumber": "ORD-123",
              "status": "CREATED",
              "totalAmount": 40.00,
              "createdAt": "2026-07-30T20:30:00",
              "orderChannel": "MARKET",
              "orderType": "MARKET_ORDER",
              "storeName": "Market Store",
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
                "createdAt": "2026-07-30T20:30:00",
                "orderChannel": "MARKET",
                "orderType": "MARKET_ORDER",
                "storeName": "Market Store"
              }],
              "number": 1,
              "totalPages": 3,
              "totalElements": 41,
              "last": false
            }
        """
    }
}
