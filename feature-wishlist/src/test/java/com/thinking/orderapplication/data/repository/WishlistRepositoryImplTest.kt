package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.WishlistApi
import com.thinking.orderapplication.config.LegacyMarketAppConfiguration
import com.thinking.orderapplication.config.FixedAppConfiguration
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class WishlistRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: WishlistRepositoryImpl
    private lateinit var accountStateRegistry: AccountScopedStateRegistry

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val gson = Gson()
        accountStateRegistry = AccountScopedStateRegistry()
        repository = WishlistRepositoryImpl(
            Retrofit.Builder()
                .baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(WishlistApi::class.java),
            gson,
            accountStateRegistry,
        )
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `successful and empty wishlist update shared backend state`() = runTest {
        assertNull(repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET).value)
        server.enqueue(jsonResponse(WISHLIST_JSON))
        val loaded = repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success
        assertEquals(5L, loaded.data.items.single().productId)
        assertEquals(loaded.data, repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET).value)

        server.enqueue(jsonResponse(EMPTY_WISHLIST_JSON))
        val empty = repository.removeProduct(OrderChannel.MARKET, 5) as ApiResult.Success
        assertEquals(emptyList<Any>(), empty.data.items)
        assertEquals(empty.data, repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET).value)
    }

    @Test
    fun `successful add updates state and failed mutation preserves it`() = runTest {
        server.enqueue(jsonResponse(WISHLIST_JSON))
        val added = repository.addProduct(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, 12) as ApiResult.Success
        assertEquals(added.data, repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET).value)
        val request = server.takeRequest()
        assertEquals("/api/wishlist/products/5?channel=MARKET", request.path)
        assertEquals(true, request.body.readUtf8().contains("\"variantId\":12"))
        assertEquals(12L, added.data.items.single().selectedVariantId)
        assertEquals("Large", added.data.items.single().selectedVariantName)
        assertEquals(java.math.BigDecimal("725.00"), added.data.items.single().price)

        server.enqueue(errorResponse(500, "Unable to update wishlist"))
        val error = repository.removeProduct(OrderChannel.MARKET, 5) as ApiResult.Error

        assertEquals("Unable to update wishlist", error.message)
        assertEquals(added.data, repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET).value)
    }

    @Test
    fun `wishlist API and network failures are safe`() = runTest {
        server.enqueue(errorResponse(500, "Something went wrong"))
        assertEquals(
            "Something went wrong",
            (repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error).message,
        )
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertEquals(
            "Unable to reach the server. Check your connection and try again.",
            (repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error).message,
        )
    }

    @Test
    fun `add maps duplicate inactive missing and unauthorized errors`() = runTest {
        listOf(
            Triple(409, "Product is already in the wishlist", 409),
            Triple(400, "Inactive products cannot be added to the wishlist", 400),
            Triple(404, "Product not found", 404),
            Triple(401, "Unauthorized", 401),
        ).forEach { (status, message, expected) ->
            server.enqueue(errorResponse(status, message))
            val error = repository.addProduct(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, null) as ApiResult.Error
            assertEquals(expected, error.statusCode)
            assertEquals(message, error.message)
        }
    }

    @Test
    fun `remove maps item not found response`() = runTest {
        server.enqueue(errorResponse(404, "Product is not present in the wishlist"))
        val error = repository.removeProduct(OrderChannel.MARKET, 5) as ApiResult.Error
        assertEquals(404, error.statusCode)
        assertEquals("Product is not present in the wishlist", error.message)
    }

    @Test
    fun `malformed response is safe and does not replace state`() = runTest {
        server.enqueue(jsonResponse("""{"wishlistId":"bad"}"""))
        val error = repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error
        assertEquals("Something went wrong. Please try again.", error.message)
        assertNull(repository.wishlist(com.thinking.orderapplication.config.OrderChannel.MARKET).value)
    }

    @Test
    fun `market excludes food and unresolved wishlist products`() = runTest {
        server.enqueue(jsonResponse(WISHLIST_JSON.replace("MARKET", "FOOD")))

        val wrongChannel = repository.getWishlist(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success

        assertEquals(emptyList<Any>(), wrongChannel.data.items)
        assertEquals("/api/wishlist?channel=MARKET", server.takeRequest().path)
    }

    @Test
    fun `Food and Market wishlist states are isolated by explicit channel`() = runTest {
        val foodJson = WISHLIST_JSON.replace("MARKET", "FOOD")
        server.enqueue(jsonResponse(foodJson))
        server.enqueue(jsonResponse(WISHLIST_JSON))

        repository.getWishlist(OrderChannel.FOOD)
        repository.getWishlist(OrderChannel.MARKET)

        assertEquals(OrderChannel.FOOD, repository.wishlist(OrderChannel.FOOD).value!!.items.single().orderChannel)
        assertEquals(OrderChannel.MARKET, repository.wishlist(OrderChannel.MARKET).value!!.items.single().orderChannel)
        assertEquals("/api/wishlist?channel=FOOD", server.takeRequest().path)
        assertEquals("/api/wishlist?channel=MARKET", server.takeRequest().path)
    }

    @Test fun `account switch clears every channel wishlist cache`() = runTest {
        server.enqueue(jsonResponse(WISHLIST_JSON.replace("MARKET", "FOOD")))
        server.enqueue(jsonResponse(WISHLIST_JSON))
        repository.getWishlist(OrderChannel.FOOD)
        repository.getWishlist(OrderChannel.MARKET)

        accountStateRegistry.clearForAccountSwitch()

        assertNull(repository.wishlist(OrderChannel.FOOD).value)
        assertNull(repository.wishlist(OrderChannel.MARKET).value)
    }

    @Test
    fun `food requests food and excludes market wishlist products`() = runTest {
        val gson = Gson()
        val foodRepository = WishlistRepositoryImpl(
            Retrofit.Builder().baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create(gson)).build()
                .create(WishlistApi::class.java),
            gson,
        )
        server.enqueue(jsonResponse(WISHLIST_JSON))

        val result = foodRepository.getWishlist(com.thinking.orderapplication.config.OrderChannel.FOOD) as ApiResult.Success

        assertEquals(emptyList<Any>(), result.data.items)
        assertEquals("/api/wishlist?channel=FOOD", server.takeRequest().path)
    }

    private fun jsonResponse(body: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    private fun errorResponse(status: Int, message: String) = MockResponse()
        .setResponseCode(status)
        .setHeader("Content-Type", "application/json")
        .setBody(
            """{"message":"$message","status":$status,"timestamp":"2026-07-30T16:30:00"}""",
        )

    private companion object {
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
                "price": 725.00,
                "stock": 0,
                "active": true,
                "inStock": false,
                "available": false,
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
