package com.thinking.foodorder

import com.google.gson.Gson
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.remote.api.StoreApi
import com.thinking.orderapplication.data.repository.StoreRepositoryImpl
import com.thinking.orderapplication.data.repository.OrderRepositoryImpl
import com.thinking.orderapplication.data.remote.api.OrderApi
import com.thinking.orderapplication.di.AppConfigurationModule
import com.thinking.orderapplication.ui.common.ApiResult
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class FoodChannelConfigurationTest {
    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer().also { it.start() } }
    @After fun tearDown() = server.shutdown()

    @Test fun `food configuration and Store repository always request FOOD`() =
        kotlinx.coroutines.test.runTest {
            val configuration = AppConfigurationModule.provideAppConfiguration()
            assertEquals(OrderChannel.FOOD, configuration.orderChannel)
            assertEquals("Food Order", configuration.applicationName)
            server.enqueue(storeResponse("FOOD", "RESTAURANT"))
            val repository = StoreRepositoryImpl(api(), Gson(), configuration)

            val result = repository.getStores() as ApiResult.Success

            assertEquals("/api/stores?channel=FOOD", server.takeRequest().path)
            assertEquals(OrderChannel.FOOD, result.data.single().orderChannel)
        }

    @Test fun `food checkout and Order history always request FOOD`() = kotlinx.coroutines.test.runTest {
        val configuration = AppConfigurationModule.provideAppConfiguration()
        val repository = OrderRepositoryImpl(orderApi(), Gson(), configuration)
        server.enqueue(orderResponse("FOOD", "FOOD_ORDER"))
        repository.checkout(3)
        assertEquals("/api/cart/checkout?channel=FOOD", server.takeRequest().path)
        server.enqueue(orderPage("FOOD", "FOOD_ORDER"))
        repository.getMyOrders(0, 20)
        assertEquals(true, server.takeRequest().path!!.contains("channel=FOOD"))
    }

    private fun api() = Retrofit.Builder().baseUrl(server.url("/"))
        .addConverterFactory(GsonConverterFactory.create()).build().create(StoreApi::class.java)

    private fun orderApi() = Retrofit.Builder().baseUrl(server.url("/"))
        .addConverterFactory(GsonConverterFactory.create()).build().create(OrderApi::class.java)

    private fun orderResponse(channel: String, type: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody("""{"id":7,"orderNumber":"ORD-F","status":"CREATED","totalAmount":100,"createdAt":null,"items":[],"orderChannel":"$channel","orderType":"$type"}""")

    private fun orderPage(channel: String, type: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody("""{"content":[{"id":7,"orderNumber":"ORD-F","status":"CREATED","totalAmount":100,"createdAt":null,"orderChannel":"$channel","orderType":"$type"}],"number":0,"totalPages":1,"totalElements":1,"last":true}""")

    private fun storeResponse(channel: String, type: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody("""[{"id":1,"code":"S","name":"Store","type":"$type","orderChannel":"$channel","description":null,"imageUrl":null,"active":true,"acceptingOrders":true,"minimumOrderAmount":0,"deliveryFee":0,"handlingFee":0,"estimatedPreparationMinutes":10,"createdAt":null,"updatedAt":null}]""")
}
