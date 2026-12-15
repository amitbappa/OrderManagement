package com.thinking.marketorder

import com.google.gson.Gson
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.remote.api.StoreApi
import com.thinking.orderapplication.data.repository.StoreRepositoryImpl
import com.thinking.orderapplication.data.repository.OrderRepositoryImpl
import com.thinking.orderapplication.data.remote.api.OrderApi
import com.thinking.orderapplication.data.remote.api.WishlistApi
import com.thinking.orderapplication.data.remote.api.ProductApi
import com.thinking.orderapplication.data.remote.api.CartApi
import com.thinking.orderapplication.data.repository.WishlistRepositoryImpl
import com.thinking.orderapplication.data.repository.ProductRepositoryImpl
import com.thinking.orderapplication.data.repository.CartRepositoryImpl
import com.thinking.orderapplication.di.AppConfigurationModule
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class MarketChannelConfigurationTest {
    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer().also { it.start() } }
    @After fun tearDown() = server.shutdown()

    @Test fun `market configuration and Store repository always request MARKET`() =
        kotlinx.coroutines.test.runTest {
            val configuration = AppConfigurationModule.provideAppConfiguration()
            assertEquals(OrderChannel.MARKET, AppConfigurationModule.provideOrderChannelProvider().orderChannel)
            assertEquals("Market Order", configuration.applicationName)
            server.enqueue(storeResponse("MARKET", "GROCERY"))
            val repository = StoreRepositoryImpl(api(), Gson())

            val result = repository.getStores(OrderChannel.MARKET) as ApiResult.Success

            assertEquals("/api/stores?channel=MARKET", server.takeRequest().path)
            assertEquals(OrderChannel.MARKET, result.data.single().orderChannel)
        }

    @Test fun `market checkout and Order history always request MARKET`() = kotlinx.coroutines.test.runTest {
        val configuration = AppConfigurationModule.provideAppConfiguration()
        val repository = OrderRepositoryImpl(orderApi(), Gson())
        server.enqueue(orderResponse("MARKET", "MARKET_ORDER"))
        repository.checkout(OrderChannel.MARKET, 3)
        assertEquals("/api/cart/checkout?channel=MARKET", server.takeRequest().path)
        server.enqueue(orderPage("MARKET", "MARKET_ORDER"))
        repository.getMyOrders(OrderChannel.MARKET, 0, 20)
        assertEquals(true, server.takeRequest().path!!.contains("channel=MARKET"))
    }

    @Test fun `market Cart mutations and failed checkout keep fixed MARKET channel`() = kotlinx.coroutines.test.runTest {
        val configuration = AppConfigurationModule.provideAppConfiguration()
        val gson = Gson()
        val cart = cartRepository(gson)
        repeat(3) { server.enqueue(json("""{"cartId":1,"items":[],"totalAmount":0}""")) }

        cart.addToCart(OrderChannel.MARKET, 5, 1, 9)
        assertEquals("/api/cart/items?channel=MARKET", server.takeRequest().path)
        cart.updateQuantity(OrderChannel.MARKET, 4, 2)
        assertEquals("/api/cart/items/4?quantity=2&channel=MARKET", server.takeRequest().path)
        cart.removeItem(OrderChannel.MARKET, 4)
        assertEquals("/api/cart/items/4?channel=MARKET", server.takeRequest().path)

        val orders = OrderRepositoryImpl(orderApi(), gson)
        server.enqueue(MockResponse().setResponseCode(409).setHeader("Content-Type", "application/json")
            .setBody("""{"message":"Cart conflict","status":409}"""))
        assertEquals(409, (orders.checkout(OrderChannel.MARKET, 3) as ApiResult.Error).statusCode)
        assertEquals("/api/cart/checkout?channel=MARKET", server.takeRequest().path)
    }

    @Test fun `market Clear Cart sends only MARKET and returns authoritative empty Cart`() = kotlinx.coroutines.test.runTest {
        val repository = cartRepository(Gson())
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(json("""{"cartId":1,"items":[],"totalAmount":0,"orderChannel":"MARKET"}"""))

        val result = repository.clearCart(OrderChannel.MARKET) as ApiResult.Success

        assertEquals(emptyList<Any>(), result.data.items)
        assertEquals("/api/cart?channel=MARKET", server.takeRequest().path)
        assertEquals("/api/cart?channel=MARKET", server.takeRequest().path)
    }

    @Test fun `market rejects FOOD Order history response`() = kotlinx.coroutines.test.runTest {
        val repository = OrderRepositoryImpl(orderApi(), Gson())
        server.enqueue(orderPage("FOOD", "FOOD_ORDER"))

        assertEquals(404, (repository.getMyOrders(OrderChannel.MARKET, 0, 20) as ApiResult.Error).statusCode)
        assertEquals(true, server.takeRequest().path!!.contains("channel=MARKET"))
    }

    @Test fun `market Wishlist Cart and detail isolation use fixed MARKET`() = kotlinx.coroutines.test.runTest {
        val configuration = AppConfigurationModule.provideAppConfiguration()
        val gson = Gson()
        val wishlist = WishlistRepositoryImpl(service(WishlistApi::class.java), gson)
        server.enqueue(json("""{"wishlistId":1,"userId":2,"items":[{"wishlistItemId":4,"productId":5,"productName":"Meal","description":null,"price":10,"stock":1,"active":true,"inStock":true,"addedAt":null,"orderChannel":"FOOD"}],"totalItems":1}"""))
        assertEquals(emptyList<Any>(), (wishlist.getWishlist(OrderChannel.MARKET) as ApiResult.Success).data.items)
        assertEquals("/api/wishlist?channel=MARKET", server.takeRequest().path)

        val cart = cartRepository(gson)
        server.enqueue(json("""{"cartId":null,"items":[],"totalAmount":0}"""))
        cart.getCart(OrderChannel.MARKET)
        assertEquals("/api/cart?channel=MARKET", server.takeRequest().path)

        val products = ProductRepositoryImpl(service(ProductApi::class.java), gson, api())
        server.enqueue(json(product("FOOD")))
        assertEquals(404, (products.getProduct(5, OrderChannel.MARKET) as ApiResult.Error).statusCode)
        assertEquals("/api/products/5?channel=MARKET", server.takeRequest().path)

        val stores = StoreRepositoryImpl(api(), gson)
        server.enqueue(storeDetail("FOOD", "RESTAURANT"))
        assertEquals(404, (stores.getStore(1, OrderChannel.MARKET) as ApiResult.Error).statusCode)
        assertEquals("/api/stores/1?channel=MARKET", server.takeRequest().path)
    }

    @Test fun `market target exposes active unavailable variant without making it orderable`() {
        val unavailable = com.thinking.orderapplication.domain.model.ProductVariant(
            3, 1, "2 kg", "DEV-QA-TOMATO-2KG-OOS", java.math.BigDecimal("2"),
            com.thinking.orderapplication.domain.model.UnitType.KILOGRAM, "KILOGRAM",
            java.math.BigDecimal("100.00"), 0, false, true, false, null, null,
        )
        val product = com.thinking.orderapplication.domain.model.Product(
            1, "Tomato", null, java.math.BigDecimal("30.00"), 100,
            null, null, true, variants = listOf(unavailable),
        )
        assertEquals(listOf(3L), product.selectableVariants.map { it.id })
        assertEquals(emptyList<Long>(), product.orderableVariants.map { it.id })
    }

    private fun cartRepository(gson: Gson) = CartRepositoryImpl(
        service(CartApi::class.java),
        gson,
        AccountScopedStateRegistry(),
        object : AccountSession {
            override suspend fun currentGeneration() = SessionGeneration("test")
            override suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean {
                update()
                return true
            }
        },
    )

    private fun api() = Retrofit.Builder().baseUrl(server.url("/"))
        .addConverterFactory(GsonConverterFactory.create()).build().create(StoreApi::class.java)

    private fun orderApi() = Retrofit.Builder().baseUrl(server.url("/"))
        .addConverterFactory(GsonConverterFactory.create()).build().create(OrderApi::class.java)

    private fun <T> service(type: Class<T>): T = Retrofit.Builder().baseUrl(server.url("/"))
        .addConverterFactory(GsonConverterFactory.create()).build().create(type)

    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)
    private fun product(channel: String) = """{"id":5,"name":"Item","description":null,"price":10,"stock":1,"createdAt":null,"updatedAt":null,"active":true,"orderChannel":"$channel"}"""
    private fun storeDetail(channel: String, type: String) = json("""{"id":1,"code":"S","name":"Store","type":"$type","orderChannel":"$channel","description":null,"imageUrl":null,"active":true,"acceptingOrders":true,"minimumOrderAmount":0,"deliveryFee":0,"handlingFee":0,"estimatedPreparationMinutes":10,"createdAt":null,"updatedAt":null}""")

    private fun orderResponse(channel: String, type: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody("""{"id":7,"orderNumber":"ORD-M","status":"CREATED","totalAmount":100,"createdAt":null,"items":[],"orderChannel":"$channel","orderType":"$type"}""")

    private fun orderPage(channel: String, type: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody("""{"content":[{"id":7,"orderNumber":"ORD-M","status":"CREATED","totalAmount":100,"createdAt":null,"orderChannel":"$channel","orderType":"$type"}],"number":0,"totalPages":1,"totalElements":1,"last":true}""")

    private fun storeResponse(channel: String, type: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody("""[{"id":1,"code":"S","name":"Store","type":"$type","orderChannel":"$channel","description":null,"imageUrl":null,"active":true,"acceptingOrders":true,"minimumOrderAmount":0,"deliveryFee":0,"handlingFee":0,"estimatedPreparationMinutes":10,"createdAt":null,"updatedAt":null}]""")
}
