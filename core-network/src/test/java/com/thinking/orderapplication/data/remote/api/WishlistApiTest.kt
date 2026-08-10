package com.thinking.orderapplication.data.remote.api

import com.google.gson.Gson
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import com.thinking.orderapplication.data.remote.dto.AddWishlistProductRequestDto

class WishlistApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: WishlistApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(Gson()))
            .build()
            .create(WishlistApi::class.java)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `get uses exact wishlist endpoint`() = runTest {
        server.enqueue(jsonResponse(WISHLIST_JSON))
        val response = api.getWishlist("MARKET")
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/wishlist?channel=MARKET", request.path)
        assertEquals(5L, response.body()?.items?.single()?.productId)
    }

    @Test
    fun `add uses product path channel and selected variant body`() = runTest {
        server.enqueue(jsonResponse(WISHLIST_JSON).setResponseCode(201))
        api.addProduct(5, "MARKET", AddWishlistProductRequestDto(12))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/wishlist/products/5?channel=MARKET", request.path)
        assertEquals(12L, Gson().fromJson(request.body.readUtf8(), Map::class.java)["variantId"].let { (it as Double).toLong() })
    }

    @Test
    fun `remove uses product ID path`() = runTest {
        server.enqueue(jsonResponse(EMPTY_WISHLIST_JSON))
        api.removeProduct(5)
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/wishlist/products/5", request.path)
    }

    private fun jsonResponse(body: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    companion object {
        const val WISHLIST_JSON = """
            {
              "wishlistId": 1,
              "userId": 2,
              "items": [{
                "wishlistItemId": 4,
                "productId": 5,
                "selectedVariantId": 12,
                "selectedVariantName": "Large",
                "productName": "Laptop",
                "description": "16GB RAM laptop",
                "price": 55000.00,
                "stock": 10,
                "active": true,
                "inStock": true,
                "available": true,
                "addedAt": "2026-07-30T16:30:00",
                "orderChannel": "MARKET"
              }],
              "totalItems": 1
            }
        """
        const val EMPTY_WISHLIST_JSON =
            """{"wishlistId":1,"userId":2,"items":[],"totalItems":0}"""
    }
}
