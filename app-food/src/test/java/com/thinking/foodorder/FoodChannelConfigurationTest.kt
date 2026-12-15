package com.thinking.foodorder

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

class FoodChannelConfigurationTest {
    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer().also { it.start() } }
    @After fun tearDown() = server.shutdown()

    @Test fun `food configuration and Store repository always request FOOD`() =
        kotlinx.coroutines.test.runTest {
            val configuration = AppConfigurationModule.provideAppConfiguration()
            assertEquals(OrderChannel.FOOD, AppConfigurationModule.provideOrderChannelProvider().orderChannel)
            assertEquals("Food Order", configuration.applicationName)
            server.enqueue(storeResponse("FOOD", "RESTAURANT"))
            val repository = StoreRepositoryImpl(api(), Gson())

            val result = repository.getStores(OrderChannel.FOOD) as ApiResult.Success

            assertEquals("/api/stores?channel=FOOD", server.takeRequest().path)
            assertEquals(OrderChannel.FOOD, result.data.single().orderChannel)
        }

    @Test fun `food checkout and Order history always request FOOD`() = kotlinx.coroutines.test.runTest {
        val configuration = AppConfigurationModule.provideAppConfiguration()
        val repository = OrderRepositoryImpl(orderApi(), Gson())
        server.enqueue(orderResponse("FOOD", "FOOD_ORDER"))
        repository.checkout(OrderChannel.FOOD, 3)
        assertEquals("/api/cart/checkout?channel=FOOD", server.takeRequest().path)
        server.enqueue(orderPage("FOOD", "FOOD_ORDER"))
        repository.getMyOrders(OrderChannel.FOOD, 0, 20)
        assertEquals(true, server.takeRequest().path!!.contains("channel=FOOD"))
    }

    @Test fun `food Cart mutations and failed checkout keep fixed FOOD channel`() = kotlinx.coroutines.test.runTest {
        val configuration = AppConfigurationModule.provideAppConfiguration()
        val gson = Gson()
        val cart = cartRepository(gson)
        repeat(3) { server.enqueue(json("""{"cartId":1,"items":[],"totalAmount":0}""")) }

        cart.addToCart(OrderChannel.FOOD, 5, 1, 9)
        assertEquals("/api/cart/items?channel=FOOD", server.takeRequest().path)
        cart.updateQuantity(OrderChannel.FOOD, 4, 2)
        assertEquals("/api/cart/items/4?quantity=2&channel=FOOD", server.takeRequest().path)
        cart.removeItem(OrderChannel.FOOD, 4)
        assertEquals("/api/cart/items/4?channel=FOOD", server.takeRequest().path)

        val orders = OrderRepositoryImpl(orderApi(), gson)
        server.enqueue(MockResponse().setResponseCode(409).setHeader("Content-Type", "application/json")
            .setBody("""{"message":"Cart conflict","status":409}"""))
        assertEquals(409, (orders.checkout(OrderChannel.FOOD, 3) as ApiResult.Error).statusCode)
        assertEquals("/api/cart/checkout?channel=FOOD", server.takeRequest().path)
    }

    @Test fun `food Clear Cart sends only FOOD and returns authoritative empty Cart`() = kotlinx.coroutines.test.runTest {
        val repository = cartRepository(Gson())
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(json("""{"cartId":1,"items":[],"totalAmount":0,"orderChannel":"FOOD"}"""))

        val result = repository.clearCart(OrderChannel.FOOD) as ApiResult.Success

        assertEquals(emptyList<Any>(), result.data.items)
        assertEquals("/api/cart?channel=FOOD", server.takeRequest().path)
        assertEquals("/api/cart?channel=FOOD", server.takeRequest().path)
    }

    @Test fun `food rejects MARKET Order history response`() = kotlinx.coroutines.test.runTest {
        val repository = OrderRepositoryImpl(orderApi(), Gson())
        server.enqueue(orderPage("MARKET", "MARKET_ORDER"))

        assertEquals(404, (repository.getMyOrders(OrderChannel.FOOD, 0, 20) as ApiResult.Error).statusCode)
        assertEquals(true, server.takeRequest().path!!.contains("channel=FOOD"))
    }

    @Test fun `food Wishlist Cart and detail isolation use fixed FOOD`() = kotlinx.coroutines.test.runTest {
        val configuration = AppConfigurationModule.provideAppConfiguration()
        val gson = Gson()
        val wishlist = WishlistRepositoryImpl(service(WishlistApi::class.java), gson)
        server.enqueue(json("""{"wishlistId":1,"userId":2,"items":[{"wishlistItemId":4,"productId":5,"productName":"Market item","description":null,"price":10,"stock":1,"active":true,"inStock":true,"addedAt":null,"orderChannel":"MARKET"}],"totalItems":1}"""))
        assertEquals(emptyList<Any>(), (wishlist.getWishlist(OrderChannel.FOOD) as ApiResult.Success).data.items)
        assertEquals("/api/wishlist?channel=FOOD", server.takeRequest().path)

        val cart = cartRepository(gson)
        server.enqueue(json("""{"cartId":null,"items":[],"totalAmount":0}"""))
        cart.getCart(OrderChannel.FOOD)
        assertEquals("/api/cart?channel=FOOD", server.takeRequest().path)

        val products = ProductRepositoryImpl(service(ProductApi::class.java), gson, api())
        server.enqueue(json(product("MARKET")))
        assertEquals(404, (products.getProduct(5, OrderChannel.FOOD) as ApiResult.Error).statusCode)
        assertEquals("/api/products/5?channel=FOOD", server.takeRequest().path)

        val stores = StoreRepositoryImpl(api(), gson)
        server.enqueue(storeDetail("MARKET", "GROCERY"))
        assertEquals(404, (stores.getStore(1, OrderChannel.FOOD) as ApiResult.Error).statusCode)
        assertEquals("/api/stores/1?channel=FOOD", server.takeRequest().path)
    }

    @Test fun `food target exposes active unavailable variant without making it orderable`() {
        val unavailable = com.thinking.orderapplication.domain.model.ProductVariant(
            3, 1, "Extra Large", "DEV-QA-PIZZA-XL-OOS", java.math.BigDecimal.ONE,
            com.thinking.orderapplication.domain.model.UnitType.PORTION, "PORTION",
            java.math.BigDecimal("449.00"), 0, false, true, false, null, null,
        )
        val product = com.thinking.orderapplication.domain.model.Product(
            1, "Margherita Pizza", null, java.math.BigDecimal("249.00"), 50,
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
        .setBody("""{"id":7,"orderNumber":"ORD-F","status":"CREATED","totalAmount":100,"createdAt":null,"items":[],"orderChannel":"$channel","orderType":"$type"}""")

    private fun orderPage(channel: String, type: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody("""{"content":[{"id":7,"orderNumber":"ORD-F","status":"CREATED","totalAmount":100,"createdAt":null,"orderChannel":"$channel","orderType":"$type"}],"number":0,"totalPages":1,"totalElements":1,"last":true}""")

    private fun storeResponse(channel: String, type: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody("""[{"id":1,"code":"S","name":"Store","type":"$type","orderChannel":"$channel","description":null,"imageUrl":null,"active":true,"acceptingOrders":true,"minimumOrderAmount":0,"deliveryFee":0,"handlingFee":0,"estimatedPreparationMinutes":10,"createdAt":null,"updatedAt":null}]""")
}
