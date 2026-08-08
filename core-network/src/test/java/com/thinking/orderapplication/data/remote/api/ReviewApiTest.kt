package com.thinking.orderapplication.data.remote.api

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.dto.CreateReviewRequestDto
import com.thinking.orderapplication.data.remote.dto.UpdateReviewRequestDto
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ReviewApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: ReviewApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ReviewApi::class.java)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `review list uses exact public product path`() = runTest {
        server.enqueue(jsonResponse(SUMMARY_JSON))
        val response = api.getProductReviews(5)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/products/5/reviews", request.path)
        assertEquals(4.5, response.body()?.averageRating)
    }

    @Test
    fun `create sends exact request and endpoint`() = runTest {
        server.enqueue(jsonResponse(REVIEW_JSON).setResponseCode(201))
        api.createReview(5, CreateReviewRequestDto(5, "Excellent"))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/products/5/reviews", request.path)
        assertEquals("""{"rating":5,"comment":"Excellent"}""", request.body.readUtf8())
    }

    @Test
    fun `update sends exact request and endpoint`() = runTest {
        server.enqueue(jsonResponse(REVIEW_JSON))
        api.updateReview(7, UpdateReviewRequestDto(4, null))
        val request = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("/api/reviews/7", request.path)
        assertEquals("""{"rating":4}""", request.body.readUtf8())
    }

    @Test
    fun `delete uses exact endpoint and accepts no content`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        val response = api.deleteReview(7)
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/reviews/7", request.path)
        assertEquals(true, response.isSuccessful)
    }

    private fun jsonResponse(body: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    companion object {
        const val REVIEW_JSON = """
            {
              "id": 7,
              "productId": 5,
              "userId": 2,
              "userName": "Amit",
              "rating": 5,
              "comment": "Excellent",
              "createdAt": "2026-07-30T13:30:00",
              "updatedAt": "2026-07-30T13:30:00"
            }
        """
        const val SUMMARY_JSON = """
            {
              "productId": 5,
              "averageRating": 4.5,
              "reviewCount": 1,
              "reviews": [$REVIEW_JSON]
            }
        """
    }
}
