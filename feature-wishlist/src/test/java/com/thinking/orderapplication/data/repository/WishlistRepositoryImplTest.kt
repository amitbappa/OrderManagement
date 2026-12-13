package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.WishlistApi
import com.thinking.orderapplication.config.LegacyMarketAppConfiguration
import com.thinking.orderapplication.config.FixedAppConfiguration
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.common.ApiErrorKind
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.data.remote.dto.WishlistResponseDto
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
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
import retrofit2.Response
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
    fun `html 404 on refresh preserves empty and populated wishlist snapshots`() = runTest {
        for (body in listOf(EMPTY_WISHLIST_JSON, WISHLIST_JSON)) {
            server.enqueue(jsonResponse(body))
            val loaded = repository.getWishlist(OrderChannel.MARKET) as ApiResult.Success
            server.enqueue(
                MockResponse().setResponseCode(404).setHeader("Content-Type", "text/html")
                    .setBody("<html><title>404 Not Found</title></html>"),
            )

            val failure = repository.getWishlist(OrderChannel.MARKET) as ApiResult.Error

            assertEquals(404, failure.statusCode)
            assertEquals(ApiErrorKind.FEATURE_UNAVAILABLE, failure.kind)
            assertEquals("Wishlist is unavailable on this connection.", failure.message)
            assertEquals(loaded.data, repository.wishlist(OrderChannel.MARKET).value)
        }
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
        assertEquals(ApiErrorKind.SERVER, error.kind)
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
        val network = repository.getWishlist(OrderChannel.MARKET) as ApiResult.Error
        assertEquals("Unable to reach the server. Check your connection and try again.", network.message)
        assertEquals(ApiErrorKind.NETWORK, network.kind)
    }

    @Test
    fun `add preserves structured duplicate inactive and missing errors`() = runTest {
        listOf(
            Triple(409, "Product is already in the wishlist", 409),
            Triple(400, "Inactive products cannot be added to the wishlist", 400),
            Triple(404, "Product not found", 404),
        ).forEach { (status, message, expected) ->
            server.enqueue(errorResponse(status, message))
            val error = repository.addProduct(com.thinking.orderapplication.config.OrderChannel.MARKET, 5, null) as ApiResult.Error
            assertEquals(expected, error.statusCode)
            assertEquals(message, error.message)
            if (status == 404) assertEquals(ApiErrorKind.NOT_FOUND, error.kind)
        }
    }

    @Test
    fun `edge failure leaves both channel snapshots intact`() = runTest {
        server.enqueue(jsonResponse(WISHLIST_JSON.replace("MARKET", "FOOD")))
        server.enqueue(jsonResponse(WISHLIST_JSON))
        val food = repository.getWishlist(OrderChannel.FOOD) as ApiResult.Success
        val market = repository.getWishlist(OrderChannel.MARKET) as ApiResult.Success
        server.enqueue(
            MockResponse().setResponseCode(404).setHeader("Content-Type", "text/html; charset=utf-8")
                .setBody("<html><title>404 Not Found</title></html>"),
        )

        val failure = repository.removeProduct(OrderChannel.MARKET, 5) as ApiResult.Error
        assertEquals(ApiErrorKind.FEATURE_UNAVAILABLE, failure.kind)
        assertEquals(404, failure.statusCode)
        assertEquals("Wishlist is unavailable on this connection.", failure.message)
        assertEquals(food.data, repository.wishlist(OrderChannel.FOOD).value)
        assertEquals(market.data, repository.wishlist(OrderChannel.MARKET).value)
    }

    @Test
    fun `session expiry and permission denial have distinct messages and clear no wishlist data`() = runTest {
        server.enqueue(jsonResponse(WISHLIST_JSON))
        val initial = repository.getWishlist(OrderChannel.MARKET) as ApiResult.Success
        server.enqueue(errorResponse(401, "Unauthorized"))
        server.enqueue(MockResponse().setResponseCode(403))
        val expired = repository.getWishlist(OrderChannel.MARKET) as ApiResult.Error
        val denied = repository.getWishlist(OrderChannel.MARKET) as ApiResult.Error
        assertEquals(ApiErrorKind.AUTHENTICATION_REQUIRED, expired.kind)
        assertEquals("Your session has expired. Please log in again.", expired.message)
        assertEquals(ApiErrorKind.PERMISSION_DENIED, denied.kind)
        assertEquals("You do not have permission to use this wishlist.", denied.message)
        assertEquals(initial.data, repository.wishlist(OrderChannel.MARKET).value)
    }

    @Test
    fun `response started before account switch cannot refill a cleared snapshot`() = runTest {
        val api = mockk<WishlistApi>()
        val pending = CompletableDeferred<Response<WishlistResponseDto>>()
        coEvery { api.getWishlist("MARKET") } coAnswers { pending.await() }
        val gson = Gson()
        val repo = WishlistRepositoryImpl(api, gson, accountStateRegistry)
        val request = async(start = CoroutineStart.UNDISPATCHED) { repo.getWishlist(OrderChannel.MARKET) }

        accountStateRegistry.clearForAccountSwitch()
        pending.complete(Response.success(gson.fromJson(WISHLIST_JSON, WishlistResponseDto::class.java)))

        assertEquals("The account changed. Refresh your wishlist.", (request.await() as ApiResult.Error).message)
        assertNull(repo.wishlist(OrderChannel.MARKET).value)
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
