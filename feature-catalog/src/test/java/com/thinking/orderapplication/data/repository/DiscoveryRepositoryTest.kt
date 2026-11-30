package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.StoreApi
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.DiscoveryResultKind
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class DiscoveryRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repo: StoreRepositoryImpl
    @Before fun setup() {
        server = MockWebServer(); server.start()
        val gson = Gson()
        repo = StoreRepositoryImpl(Retrofit.Builder().baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(gson)).build().create(StoreApi::class.java), gson)
    }
    @After fun close() = server.shutdown()
    private fun respond(body: String, code: Int = 200) { server.enqueue(MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)) }

    @Test fun `server labels defaults kinds revision and virtual All map without menu IDs`() = runTest {
        respond(METADATA)
        val result = repo.getDiscoveryMetadata("bn-IN") as ApiResult.Success
        assertEquals("ভাত", result.data.categories[1].label)
        assertEquals(listOf(DiscoveryResultKind.DISHES), result.data.categories[1].supportedResultKinds)
        assertEquals(DiscoveryResultKind.DISHES, result.data.categories[1].defaultResultKind)
        assertEquals("/api/discovery/categories?channel=FOOD&locale=bn-IN", server.takeRequest().path)
    }

    @Test fun `dish summary uses exact server price currency merchant and preview not minimum`() = runTest {
        respond(envelope(DISH))
        val result = repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES) as ApiResult.Success
        val item = result.data.dishes.single()
        assertEquals("INR", item.currency); assertEquals("220.00", item.amount.toPlainString())
        assertEquals("Restaurant A", item.product.storeName); assertEquals(10L, item.product.storeId)
        assertEquals(3, item.activeVariantCount); assertEquals(1, item.product.variants.size)
        assertEquals(201L, item.product.defaultVariantId); assertFalse(item.browseOnly)
        assertEquals("/api/discovery/dishes?channel=FOOD&categoryKey=biryani&limit=20&sort=ID_DESC&itemAvailability=ANY", server.takeRequest().path)
    }

    @Test fun `cursor is opaque encoded unchanged and query binding validated`() = runTest {
        respond(envelope(DISH))
        assertTrue(repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES, "signed+/=token") is ApiResult.Success)
        val url = server.takeRequest().requestUrl!!
        assertEquals("signed+/=token", url.queryParameter("cursor")); assertEquals("20", url.queryParameter("limit"))
        respond(envelope(DISH).replace("\"categoryKey\":\"biryani\"", "\"categoryKey\":\"pizza\""))
        assertTrue(repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES) is ApiResult.Error)
    }

    @Test fun `partial unknown availability preserves data and never implies available`() = runTest {
        respond(envelope(DISH.replace("\"available\":true,\"customerMessage\"", "\"available\":null,\"customerMessage\"")
            .replace("\"storeStatus\":\"AVAILABLE\"", "\"storeStatus\":\"UNKNOWN\"").replace("\"browseOnly\":false", "\"browseOnly\":true"), partial = true))
        val result = repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES) as ApiResult.Success
        assertTrue(result.data.partial); assertTrue(result.data.dishes.single().browseOnly)
        assertEquals("UNKNOWN", result.data.dishes.single().storeStatus)
        assertEquals(listOf("STORE_AVAILABILITY_UNKNOWN"), result.data.warningCodes)
    }

    @Test fun `no orderable variant shows reference price without invented stock`() = runTest {
        val item = Gson().fromJson(DISH, com.google.gson.JsonObject::class.java)
        item.getAsJsonObject("product").add("variantPreview", null)
        item.getAsJsonObject("displayPrice").apply { addProperty("amount", "180.00"); addProperty("kind", "REFERENCE"); add("variantId", null) }
        item.getAsJsonObject("availability").apply { addProperty("hasOrderableVariant", false); addProperty("browseOnly", true) }
        respond(envelope(item.toString()))
        val result = repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES) as ApiResult.Success
        assertEquals("REFERENCE", result.data.dishes.single().priceKind)
        assertEquals("180.00", result.data.dishes.single().amount.toPlainString())
        assertTrue(result.data.dishes.single().product.variants.isEmpty()); assertTrue(result.data.dishes.single().browseOnly)
    }

    @Test fun `restaurants retain existing Store DTO and unknown wrapper overrides accepting orders`() = runTest {
        val store = """{"id":10,"code":"A","name":"Restaurant A","type":"RESTAURANT","orderChannel":"FOOD","active":true,"acceptingOrders":true,"currency":"INR","minimumOrderAmount":0,"deliveryFee":0,"handlingFee":0,"estimatedPreparationMinutes":10,"availability":null}"""
        respond(envelope("""{"store":$store,"match":{"categoryKey":"bengali","basis":"APPROVED_STORE_CUISINE"},"serviceability":"NOT_EVALUATED","availabilityStatus":"UNKNOWN"}""", kind = "RESTAURANTS", key = "bengali", partial = true))
        val result = repo.getDiscoveryPage("bengali", DiscoveryResultKind.RESTAURANTS) as ApiResult.Success
        assertEquals("UNKNOWN", result.data.restaurants.single().availabilityStatus)
        assertTrue(result.data.restaurants.single().store.acceptingOrders)
        val path = server.takeRequest().requestUrl!!
        assertEquals("/api/discovery/restaurants", path.encodedPath); assertNull(path.queryParameter("itemAvailability"))
    }

    @Test fun `typed disabled retired cursor and backend errors never become empty success`() = runTest {
        for ((status, code) in listOf(404 to "DISCOVERY_NOT_ENABLED", 410 to "DISCOVERY_CATEGORY_RETIRED", 410 to "DISCOVERY_CURSOR_EXPIRED", 409 to "DISCOVERY_QUERY_CHANGED", 503 to "DISCOVERY_TEMPORARILY_UNAVAILABLE")) {
            respond("""{"message":"Failure","status":$status,"code":"$code","timestamp":"2026-10-19T08:00:00Z"}""", status)
            val result = repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES) as ApiResult.Error
            assertEquals(status, result.statusCode); assertEquals(code, result.code)
        }
    }

    @Test fun `malformed metadata and mismatched ownership or price fail conservatively`() = runTest {
        respond(METADATA.replace("\"defaultResultKind\":\"DISHES\"", "\"defaultResultKind\":\"RESTAURANTS\""))
        assertTrue(repo.getDiscoveryMetadata("en") is ApiResult.Error)
        for (item in listOf(DISH.replace("\"storeId\":10", "\"storeId\":11"), DISH.replace("\"amount\":\"220.00\"", "\"amount\":\"1.00\""), DISH.replace("\"orderChannel\":\"FOOD\"", "\"orderChannel\":\"MARKET\""))) {
            respond(envelope(item)); assertTrue(repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES) is ApiResult.Error)
        }
    }

    @Test fun `empty page succeeds but missing body and failed query do not`() = runTest {
        respond(envelope("")); val result = repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES) as ApiResult.Success
        assertTrue(result.data.dishes.isEmpty()); assertFalse(result.data.hasNext)
        respond("", 204); assertTrue(repo.getDiscoveryPage("biryani", DiscoveryResultKind.DISHES) is ApiResult.Error)
    }

    companion object {
        private const val METADATA = """{"channel":"FOOD","taxonomyRevision":12,"locale":"bn-IN","locationMode":"NOT_EVALUATED","categories":[{"key":"all","kind":"ALL","label":"All","labelLocale":"en","defaultResultKind":"RESTAURANTS","supportedResultKinds":["DISHES","RESTAURANTS"],"dishScope":"ALL_FOOD_MENU_PRODUCTS"},{"key":"biryani","kind":"DISH_FAMILY","label":"ভাত","labelLocale":"bn","defaultResultKind":"DISHES","supportedResultKinds":["DISHES"],"dishScope":"EXPLICIT_PRODUCT_CLASSIFICATION"}]}"""
        private const val DISH = """{"product":{"id":101,"storeId":10,"storeName":"Restaurant A","orderChannel":"FOOD","name":"Chicken Biryani","description":null,"imageUrl":null,"productType":"PREPARED_FOOD","menuCategoryId":7,"menuCategoryName":"Indian","active":true,"available":true,"customizable":false,"defaultVariantId":201,"referencePrice":"180.00","activeVariantCount":3,"variantPreview":{"id":201,"productId":101,"name":"Regular","quantityValue":"1.000","unitType":"PORTION","price":"220.00","stock":7,"defaultVariant":true,"active":true,"available":true,"version":0}},"merchant":{"id":10,"name":"Restaurant A","orderChannel":"FOOD","currency":"INR","available":true,"customerMessage":"Store is open"},"displayPrice":{"amount":"220.00","currency":"INR","variantId":201,"kind":"VARIANT"},"availability":{"itemAvailable":true,"hasOrderableVariant":true,"storeStatus":"AVAILABLE","serviceability":"NOT_EVALUATED","browseOnly":false},"match":{"categoryKey":"biryani","basis":"APPROVED_PRODUCT_CLASSIFICATION"}}"""
        private fun envelope(item: String, kind: String = "DISHES", key: String = "biryani", partial: Boolean = false) = """{"query":{"channel":"FOOD","categoryKey":"$key","resultKind":"$kind","sort":"ID_DESC","itemAvailability":${if (kind == "DISHES") "\"ANY\"" else "null"}},"taxonomyRevision":12,"evaluatedAt":"2026-10-19T08:00:00Z","dataStatus":"${if (partial) "PARTIAL" else "COMPLETE"}","warnings":${if (partial) "[{\"code\":\"STORE_AVAILABILITY_UNKNOWN\",\"storeIds\":[10]}]" else "[]"},"items":[$item],"page":{"limit":20,"hasNext":false,"nextCursor":null,"snapshotMaxId":101}}"""
    }
}
