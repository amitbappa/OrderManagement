package com.thinking.orderapplication.data.remote.api

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.thinking.orderapplication.data.remote.dto.AddToCartRequestDto
import com.thinking.orderapplication.domain.auth.SessionGeneration
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class CartApiTest {
    private lateinit var server: MockWebServer
    private val generation = SessionGeneration("test")
    private lateinit var api: CartApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CartApi::class.java)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `get cart uses exact endpoint`() = kotlinx.coroutines.test.runTest {
        server.enqueue(cartResponse())
        api.getCart("MARKET", generation)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/cart?channel=MARKET", request.path)
    }

    @Test
    fun `add item uses exact body contract`() = kotlinx.coroutines.test.runTest {
        server.enqueue(cartResponse())
        api.addToCart("MARKET", AddToCartRequestDto(productId = 10, quantity = 2), generation)
        val request = server.takeRequest()
        val json = JsonParser.parseString(request.body.readUtf8()).asJsonObject
        assertEquals("POST", request.method)
        assertEquals("/api/cart/items?channel=MARKET", request.path)
        assertEquals(setOf("productId", "quantity"), json.keySet())
        assertEquals(10L, json["productId"].asLong)
        assertEquals(2, json["quantity"].asInt)
    }

    @Test
    fun `add variant item sends backend variant contract`() = kotlinx.coroutines.test.runTest {
        server.enqueue(cartResponse())
        api.addToCart("FOOD", AddToCartRequestDto(10, 2, variantId = 24, selectedOptionIds = emptyList()), generation)
        val json = JsonParser.parseString(server.takeRequest().body.readUtf8()).asJsonObject

        assertEquals(24L, json["variantId"].asLong)
        assertTrue(json["selectedOptionIds"].asJsonArray.isEmpty)
    }

    @Test
    fun `update item uses cart item ID and quantity query parameter`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(cartResponse())
            api.updateQuantity(cartItemId = 4, quantity = 3, channel = "FOOD", generation)
            val request = server.takeRequest()
            assertEquals("PUT", request.method)
            assertEquals("/api/cart/items/4?quantity=3&channel=FOOD", request.path)
        }

    @Test
    fun `remove item uses cart item ID`() = kotlinx.coroutines.test.runTest {
        server.enqueue(cartResponse())
        api.removeItem(cartItemId = 4, channel = "MARKET", generation)
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/cart/items/4?channel=MARKET", request.path)
    }

    private fun cartResponse() = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(CART_JSON)

    private companion object {
        const val CART_JSON =
            """{"cartId":1,"items":[],"totalAmount":0}"""
    }
}
