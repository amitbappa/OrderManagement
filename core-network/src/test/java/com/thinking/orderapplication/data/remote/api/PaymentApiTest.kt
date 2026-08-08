package com.thinking.orderapplication.data.remote.api

import com.google.gson.GsonBuilder
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.*
import org.junit.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class PaymentApiTest {
    private lateinit var server: MockWebServer; private lateinit var api: PaymentApi
    @Before fun setup() { server = MockWebServer(); server.start(); api = Retrofit.Builder().baseUrl(server.url("/"))
        .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create())).build().create(PaymentApi::class.java) }
    @After fun close() = server.shutdown()
    @Test fun `initialization sends method only`() = runTest {
        server.enqueue(MockResponse().setResponseCode(201).setBody(json("PENDING")))
        api.initialize(30, com.thinking.orderapplication.data.remote.dto.InitializePaymentRequestDto())
        val request = server.takeRequest(); Assert.assertEquals("/api/orders/30/payments", request.path)
        Assert.assertEquals("{\"method\":\"SANDBOX\"}", request.body.readUtf8())
    }
    @Test fun `processing sends typed scenario`() = runTest {
        server.enqueue(MockResponse().setBody(json("SUCCESS")))
        api.process(10, com.thinking.orderapplication.data.remote.dto.SandboxPaymentRequestDto("SANDBOX_SUCCESS"))
        val request = server.takeRequest(); Assert.assertEquals("/api/payments/10/sandbox/process", request.path)
        Assert.assertEquals("{\"scenario\":\"SANDBOX_SUCCESS\"}", request.body.readUtf8())
    }
    @Test fun `payment lookup uses authoritative Order endpoint`() = runTest {
        server.enqueue(MockResponse().setBody(json("PENDING")))
        api.getForOrder(30)
        val request = server.takeRequest()
        Assert.assertEquals("GET", request.method)
        Assert.assertEquals("/api/orders/30/payment", request.path)
    }
    @Test fun `retry uses existing Payment identity`() = runTest {
        server.enqueue(MockResponse().setBody(json("PENDING")))
        api.retry(10)
        val request = server.takeRequest()
        Assert.assertEquals("POST", request.method)
        Assert.assertEquals("/api/payments/10/retry", request.path)
        Assert.assertEquals(0L, request.bodySize)
    }
    private fun json(status: String) = """{"id":10,"paymentReference":"PAY-X","amount":500.00,"method":"SANDBOX","currency":"INR","status":"$status","orderId":30,"orderNumber":"ORD-30","orderStatus":"CREATED","createdAt":"2026-07-31T12:00:00","updatedAt":"2026-07-31T12:00:00"}"""
}
