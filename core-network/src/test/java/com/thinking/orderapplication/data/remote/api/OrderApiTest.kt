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

    @Test
    fun `billing uses typed order and document IDs and preserves PDF errors`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse("""[{"obligationId":4,"type":"CREDIT_NOTE","status":"ISSUED","issuer":"QA",
            "documentId":9,"number":"QA/00001","synthetic":true}]"""))
        val list = api.getBillingDocuments(7L).body()!!.single()
        assertEquals("/api/orders/7/billing", server.takeRequest().path)
        assertEquals("CREDIT_NOTE", list.type)
        assertEquals(9L, list.documentId)
        server.enqueue(MockResponse().setResponseCode(503))
        val retry = api.getBillingPdf(7L, 9L)
        assertEquals(503, retry.code())
        retry.errorBody()?.close()
        assertEquals("/api/orders/7/billing/9/pdf", server.takeRequest().path)
        server.enqueue(MockResponse().setHeader("Content-Type", "application/pdf")
            .setHeader("X-Document-SHA256", "synthetic-hash").setBody("%PDF-1.7"))
        val ok = api.getBillingPdf(7L, 9L)
        assertEquals("synthetic-hash", ok.headers()["X-Document-SHA256"])
        assertEquals("%PDF-1.7", ok.body()?.use { it.string() })
        assertEquals("/api/orders/7/billing/9/pdf", server.takeRequest().path)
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

            val response = api.checkout(
                "FOOD",
                CheckoutRequestDto(3, expectedPayableAmount = java.math.BigDecimal("40.00")),
            )
            val request = server.takeRequest()

            assertEquals("POST", request.method)
            assertEquals("/api/cart/checkout?channel=FOOD", request.path)
            assertEquals(
                "{\"addressId\":3,\"expectedPayableAmount\":40.00}",
                request.body.readUtf8(),
            )
            assertEquals("ORD-123", response.body()?.orderNumber)
        }

    @Test
    fun `history uses exact pageable endpoint and sort`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse(ORDER_PAGE_JSON))

            val response = api.getMyOrders(1, 20, "createdAt,desc", "MARKET")
            val request = server.takeRequest()

            assertEquals("GET", request.method)
            assertEquals(
                "/api/orders/my?page=1&size=20&sort=createdAt%2Cdesc&channel=MARKET",
                request.path,
            )
            assertEquals(7L, response.body()?.content?.single()?.id)
        }

    @Test
    fun `details uses order ID path`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse(ORDER_JSON))

        val response = api.getOrderDetails(7, "FOOD")
        val request = server.takeRequest()

        assertEquals("GET", request.method)
        assertEquals("/api/orders/7?channel=FOOD", request.path)
        assertEquals("Keyboard", response.body()?.items?.single()?.productName)
    }

    @Test
    fun `preview sends only safe body fields and channel query`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse(PREVIEW_JSON))
        api.preview("FOOD", CheckoutRequestDto(3, "Call on arrival"))
        val request = server.takeRequest()
        assertEquals("/api/checkout/preview?channel=FOOD", request.path)
        assertEquals("POST", request.method)
        assertEquals(
            "{\"addressId\":3,\"deliveryInstructions\":\"Call on arrival\"}",
            request.body.readUtf8(),
        )
    }

    @Test
    fun `history tracking and cancellation use order ID and channel`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse("[]"))
        api.getOrderHistory(7, "FOOD")
        assertEquals("/api/orders/7/history?channel=FOOD", server.takeRequest().path)
        server.enqueue(jsonResponse("""{"id":1,"orderId":7}"""))
        api.getTracking(7, "MARKET")
        assertEquals("/api/orders/7/tracking?channel=MARKET", server.takeRequest().path)
        server.enqueue(jsonResponse(ORDER_JSON))
        api.cancelOrder(7, "MARKET")
        val cancel = server.takeRequest()
        assertEquals("PUT", cancel.method)
        assertEquals("/api/orders/7/cancel?channel=MARKET", cancel.path)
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
                "createdAt": "2026-07-30T20:30:00"
                ,"orderChannel": "MARKET",
                "orderType": "MARKET_ORDER",
                "storeName": "Market Store"
              }],
              "number": 1,
              "totalPages": 3,
              "totalElements": 41,
              "last": false
            }
        """

        const val PREVIEW_JSON = """
            {"store":{"id":1,"name":"Restaurant","type":"RESTAURANT","acceptingOrders":true},
             "items":[],"address":{"fullName":"Amit"},
             "priceBreakdown":{"itemTotal":100,"optionTotal":0,"deliveryFee":10,"handlingFee":0,"tax":0,"discount":0,"payableAmount":110},
             "estimatedPreparationMinutes":20,"availablePaymentMethods":["SANDBOX"]}
        """
    }
}
