package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.CartApi
import com.thinking.orderapplication.domain.common.ApiResult
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.math.BigDecimal
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertNull
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.awaitAll

class CartRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: CartRepositoryImpl
    private lateinit var session: TestAccountSession
    private lateinit var accountStateRegistry: AccountScopedStateRegistry
    private lateinit var cartApi: CartApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val gson = Gson()
        cartApi = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(CartApi::class.java)
        accountStateRegistry = AccountScopedStateRegistry()
        session = TestAccountSession(accountStateRegistry)
        repository = CartRepositoryImpl(cartApi, gson, accountStateRegistry, session)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `grouped Market preserves Food and counts all store units after scoped mutations`() = runTest {
        repository = CartRepositoryImpl(cartApi, Gson(), accountStateRegistry, session, marketBasketEndpoint = true)
        val first = """{"storeId":7,"storeName":"Fresh","currency":"INR","cart":{
            "cartId":71,"items":[{"id":710,"productId":1,"productName":"Tomatoes","variantName":"500 g",
            "price":10,"quantity":2,"total":20}],"totalAmount":20}}"""
        val second = """{"storeId":8,"storeName":"Pantry","currency":"INR","cart":{
            "cartId":81,"items":[{"id":810,"productId":2,"productName":"Rice",
            "price":30,"quantity":3,"total":90}],"totalAmount":90}}"""
        server.enqueue(jsonResponse(CART_JSON))
        server.enqueue(jsonResponse("""{"groups":[$first,$second]}"""))
        repository.getCart(OrderChannel.FOOD)
        val basket = (repository.addToCart(OrderChannel.MARKET, 2, 3, 21) as ApiResult.Success).data
        assertEquals(listOf(7L, 8L), basket.marketGroups?.map { it.scope.storeId })
        assertEquals("500 g", basket.marketGroups?.first()?.cart?.items?.single()?.variantName)
        assertEquals(7, repository.totalItemCount.value)

        server.enqueue(jsonResponse("""{"groups":[${first.replace("\"quantity\":2", "\"quantity\":4")},$second]}"""))
        repository.updateQuantity(OrderChannel.MARKET, 710, 4)
        assertEquals(9, repository.totalItemCount.value)

        server.enqueue(jsonResponse("""{"groups":[$second]}"""))
        repository.removeItem(OrderChannel.MARKET, 710)
        assertEquals(5, repository.totalItemCount.value)
        assertEquals(listOf(8L), repository.cart(OrderChannel.MARKET).value?.marketGroups?.map { it.scope.storeId })
        assertEquals(2, repository.cart(OrderChannel.FOOD).value?.items?.single()?.quantity)
        assertEquals("/api/cart?channel=FOOD", server.takeRequest().path)
        assertEquals("/api/v2/market/basket/items", server.takeRequest().path)
        assertEquals("/api/v2/market/basket/items/710?quantity=4", server.takeRequest().path)
        assertEquals("/api/v2/market/basket/items/710", server.takeRequest().path)
    }

    @Test
    fun `successful cart retrieval preserves backend totals`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse(CART_JSON))
            val result = repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success
            assertEquals(BigDecimal("40.00"), result.data.totalAmount)
            assertEquals(BigDecimal("40.00"), result.data.items.single().total)
        }

    @Test
    fun `empty cart response is successful`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse("""{"cartId":null,"items":[],"totalAmount":0}"""))
        val result = repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success
        assertTrue(result.data.items.isEmpty())
        assertEquals(BigDecimal.ZERO, result.data.totalAmount)
    }

    @Test
    fun `shared cart badge reflects repository state and clears on account switch`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse(CART_JSON))

        repository.getCart(OrderChannel.MARKET)

        assertEquals(2, repository.totalItemCount.value)
        assertEquals(2, repository.cart(OrderChannel.MARKET).value?.items?.sumOf { it.quantity })
        accountStateRegistry.clearForAccountSwitch()
        assertEquals(0, repository.totalItemCount.value)
        assertEquals(null, repository.cart(OrderChannel.MARKET).value)
    }

    @Test
    fun `concurrent Food and Market cart reads keep independent query channels`() =
        kotlinx.coroutines.test.runTest {
            repeat(2) { server.enqueue(jsonResponse("""{"cartId":null,"items":[],"totalAmount":0}""")) }

            listOf(
                async { repository.getCart(OrderChannel.FOOD) },
                async { repository.getCart(OrderChannel.MARKET) },
            ).awaitAll()

            assertEquals(
                setOf("/api/cart?channel=FOOD", "/api/cart?channel=MARKET"),
                setOf(server.takeRequest().path, server.takeRequest().path),
            )
        }

    @Test
    fun `cart retrieval API error maps backend message`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(errorResponse(500, "Something went wrong"))
            val result = repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error
            assertEquals("Something went wrong", result.message)
            assertEquals(500, result.statusCode)
        }

    @Test
    fun `network error is user safe`() = kotlinx.coroutines.test.runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val result = repository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error
        assertEquals(
            "Unable to reach the server. Check your connection and try again.",
            result.message,
        )
    }

    @Test
    fun `successful add to cart returns updated cart`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse(CART_JSON))
            val result = repository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, 10, 2) as ApiResult.Success
            assertEquals(2, result.data.items.single().quantity)
        }

    @Test
    fun `add validation error maps backend message`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(errorResponse(400, "Product and a positive quantity are required"))
            val result = repository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, 10, 0) as ApiResult.Error
            assertEquals("Product and a positive quantity are required", result.message)
        }

    @Test
    fun `out of stock response maps backend message`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(errorResponse(409, "Not enough stock for Keyboard"))
            val result = repository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, 10, 20) as ApiResult.Error
            assertEquals("Not enough stock for Keyboard", result.message)
        }

    @Test
    fun `successful quantity update returns authoritative response`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(jsonResponse(CART_JSON))
            val result = repository.updateQuantity(com.thinking.orderapplication.config.OrderChannel.MARKET, 4, 2) as ApiResult.Success
            assertEquals(BigDecimal("40.00"), result.data.totalAmount)
        }

    @Test
    fun `invalid quantity update maps error`() = kotlinx.coroutines.test.runTest {
        server.enqueue(errorResponse(409, "Not enough stock for Keyboard"))
        val result = repository.updateQuantity(com.thinking.orderapplication.config.OrderChannel.MARKET, 4, 8) as ApiResult.Error
        assertEquals(409, result.statusCode)
    }

    @Test
    fun `successful removal returns empty cart`() = kotlinx.coroutines.test.runTest {
        server.enqueue(jsonResponse("""{"cartId":2,"items":[],"totalAmount":0}"""))
        val result = repository.removeItem(com.thinking.orderapplication.config.OrderChannel.MARKET, 4) as ApiResult.Success
        assertTrue(result.data.items.isEmpty())
    }

    @Test
    fun `missing cart item maps not found response`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(errorResponse(404, "Cart item not found"))
            val result = repository.removeItem(com.thinking.orderapplication.config.OrderChannel.MARKET, 99) as ApiResult.Error
            assertEquals("Cart item not found", result.message)
        }

    @Test
    fun `clear Cart sends configured channel then reloads authoritative empty Cart`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(MockResponse().setResponseCode(204))
            server.enqueue(jsonResponse("""{"cartId":2,"items":[],"totalAmount":0}"""))

            val result = repository.clearCart(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Success

            assertTrue(result.data.items.isEmpty())
            val clearRequest = server.takeRequest()
            val reloadRequest = server.takeRequest()
            assertEquals("DELETE", clearRequest.method)
            assertEquals("/api/cart?channel=MARKET", clearRequest.path)
            assertEquals("GET", reloadRequest.method)
            assertEquals("/api/cart?channel=MARKET", reloadRequest.path)
        }

    @Test
    fun `clear Cart error preserves backend message without reload`() =
        kotlinx.coroutines.test.runTest {
            server.enqueue(errorResponse(500, "Cart could not be cleared"))

            val result = repository.clearCart(com.thinking.orderapplication.config.OrderChannel.MARKET) as ApiResult.Error

            assertEquals("Cart could not be cleared", result.message)
            assertEquals(1, server.requestCount)
        }

    @Test fun `late successful cart read after logout cannot repopulate snapshot or badge`() = runTest {
        server.enqueue(jsonResponse(CART_JSON))
        repository.getCart(OrderChannel.MARKET)
        assertEquals(2, repository.totalItemCount.value)
        val held = holdFirstMarketRead()
        val pending = async { repository.getCart(OrderChannel.MARKET) }
        try {
            held.started.await()
            session.replaceWith(null)

            assertNull(repository.cart(OrderChannel.MARKET).value)
            assertEquals(0, repository.totalItemCount.value)
            held.release.countDown()
            assertTrue(pending.await() is ApiResult.Error)
            assertNull(repository.cart(OrderChannel.MARKET).value)
            assertEquals(0, repository.totalItemCount.value)
        } finally {
            held.release.countDown()
        }
    }

    @Test fun `old success cannot overwrite replacement session after concurrent FOOD and MARKET successes`() = runTest {
        val held = holdFirstMarketRead()
        val oldMarket = async { repository.getCart(OrderChannel.MARKET) }
        try {
            held.started.await()
            session.replaceWith(SessionGeneration("replacement"))
            val food = async { repository.getCart(OrderChannel.FOOD) }
            val market = async { repository.getCart(OrderChannel.MARKET) }
            assertTrue(awaitAll(food, market).all { it is ApiResult.Success })
            assertEquals(7, repository.cart(OrderChannel.FOOD).value?.items?.single()?.quantity)
            assertEquals(4, repository.cart(OrderChannel.MARKET).value?.items?.single()?.quantity)
            assertEquals(11, repository.totalItemCount.value)

            held.release.countDown()
            assertTrue(oldMarket.await() is ApiResult.Error)
            assertEquals(4, repository.cart(OrderChannel.MARKET).value?.items?.single()?.quantity)
            assertEquals(11, repository.totalItemCount.value)
        } finally {
            held.release.countDown()
        }
    }

    private fun holdFirstMarketRead(): HeldRead {
        val held = HeldRead()
        val firstMarket = AtomicBoolean(true)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val channel = request.requestUrl?.queryParameter("channel")
                if (channel == "MARKET" && firstMarket.getAndSet(false)) {
                    held.started.complete(Unit)
                    check(held.release.await(10, TimeUnit.SECONDS))
                    return jsonResponse(CART_JSON)
                }
                val count = if (channel == "FOOD") 7 else 4
                return jsonResponse(CART_JSON.replace("\"quantity\": 2", "\"quantity\": $count"))
            }
        }
        return held
    }

    private class HeldRead(
        val started: CompletableDeferred<Unit> = CompletableDeferred(),
        val release: CountDownLatch = CountDownLatch(1),
    )

    private class TestAccountSession(private val registry: AccountScopedStateRegistry) : AccountSession {
        private val mutex = Mutex()
        private var generation: SessionGeneration? = SessionGeneration("initial")

        override suspend fun currentGeneration(): SessionGeneration? = mutex.withLock { generation }

        override suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean =
            mutex.withLock {
                if (generation != this.generation) return@withLock false
                update()
                true
            }

        suspend fun replaceWith(replacement: SessionGeneration?) = mutex.withLock {
            registry.clearForAccountSwitch()
            generation = replacement
        }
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
        const val CART_JSON = """
            {
              "cartId": 2,
              "items": [{
                "id": 4,
                "productId": 10,
                "productName": "Keyboard",
                "price": 20.00,
                "quantity": 2,
                "total": 40.00
              }],
              "totalAmount": 40.00
            }
        """
    }
}
