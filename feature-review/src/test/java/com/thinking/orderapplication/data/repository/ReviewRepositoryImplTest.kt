package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.ReviewApi
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.common.ApiErrorKind
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ReviewRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: ReviewRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val gson = Gson()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ReviewApi::class.java)
        repository = ReviewRepositoryImpl(api, gson)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `successful and empty review summaries map`() = runTest {
        server.enqueue(jsonResponse(SUMMARY_JSON))
        val success = repository.getProductReviews(5) as ApiResult.Success
        assertEquals(4.5, success.data.averageRating, 0.0)
        assertEquals("Amit", success.data.reviews.single().userName)

        server.enqueue(
            jsonResponse(
                """{"productId":5,"averageRating":0.0,"reviewCount":0,"reviews":[]}""",
            ),
        )
        val empty = repository.getProductReviews(5) as ApiResult.Success
        assertEquals(emptyList<Any>(), empty.data.reviews)
    }

    @Test
    fun `review list API and network errors are safe`() = runTest {
        server.enqueue(errorResponse(404, "Product not found with id: 5"))
        val apiError = repository.getProductReviews(5) as ApiResult.Error
        assertEquals(404, apiError.statusCode)
        assertEquals(ApiErrorKind.NOT_FOUND, apiError.kind)
        assertEquals("Product not found with id: 5", apiError.message)

        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val network = repository.getProductReviews(5) as ApiResult.Error
        assertEquals(ApiErrorKind.NETWORK, network.kind)
        assertEquals(
            "Unable to reach the server. Check your connection and try again.",
            network.message,
        )
    }

    @Test
    fun `edge html and unknown json 404 are different from a missing product`() = runTest {
        server.enqueue(MockResponse().setResponseCode(404).setHeader("Content-Type", "text/html")
            .setBody("<html><title>404 Not Found</title></html>"))
        server.enqueue(jsonResponse("""{"unknown":"not found"}""").setResponseCode(404))
        val edge = repository.getProductReviews(5) as ApiResult.Error
        val unknown = repository.getProductReviews(5) as ApiResult.Error
        assertEquals(404, edge.statusCode)
        assertEquals(ApiErrorKind.FEATURE_UNAVAILABLE, edge.kind)
        assertEquals("Reviews are unavailable on this connection.", edge.message)
        assertEquals(ApiErrorKind.UNEXPECTED, unknown.kind)
        assertEquals("The review request could not be completed.", unknown.message)
    }

    @Test
    fun `blocked review writes report feature unavailable for create update and delete`() = runTest {
        repeat(3) {
            server.enqueue(MockResponse().setResponseCode(404).setHeader("Content-Type", "text/html")
                .setBody("<html><title>404 Not Found</title></html>"))
        }

        val results = listOf(
            repository.createReview(5, 4, "Draft"),
            repository.updateReview(7, 4, "Draft"),
            repository.deleteReview(7),
        )
        results.forEach { result ->
            val error = result as ApiResult.Error
            assertEquals(404, error.statusCode)
            assertEquals(ApiErrorKind.FEATURE_UNAVAILABLE, error.kind)
            assertEquals("Reviews are unavailable on this connection.", error.message)
        }
        assertEquals(listOf("POST", "PUT", "DELETE"), List(3) { server.takeRequest().method })
    }

    @Test
    fun `reviews distinguish expired forbidden and server responses`() = runTest {
        server.enqueue(errorResponse(401, "Unauthorized"))
        server.enqueue(errorResponse(403, "Access denied"))
        server.enqueue(errorResponse(500, "An unexpected error occurred"))
        val expired = repository.createReview(5, 5, null) as ApiResult.Error
        val forbidden = repository.deleteReview(7) as ApiResult.Error
        val serverFailure = repository.getProductReviews(5) as ApiResult.Error
        assertEquals(ApiErrorKind.AUTHENTICATION_REQUIRED, expired.kind)
        assertEquals("Your session has expired. Please log in again.", expired.message)
        assertEquals(ApiErrorKind.PERMISSION_DENIED, forbidden.kind)
        assertEquals("Access denied", forbidden.message)
        assertEquals(ApiErrorKind.SERVER, serverFailure.kind)
        assertEquals(500, serverFailure.statusCode)
    }

    @Test
    fun `create handles success eligibility duplicate and invalid rating`() = runTest {
        server.enqueue(jsonResponse(REVIEW_JSON).setResponseCode(201))
        assertEquals(
            7L,
            (repository.createReview(5, 5, "Excellent") as ApiResult.Success).data.id,
        )

        listOf(
            Triple(401, "Your session has expired. Please log in again.", 401),
            Triple(400, "You can review only products from delivered orders", 400),
            Triple(409, "You have already reviewed this product", 409),
            Triple(400, "Rating must be at least 1", 400),
        ).forEach { (status, message, expected) ->
            server.enqueue(errorResponse(status, message))
            val error = repository.createReview(5, 1, null) as ApiResult.Error
            assertEquals(expected, error.statusCode)
            assertEquals(message, error.message)
        }
    }

    @Test
    fun `update handles success forbidden and not found`() = runTest {
        server.enqueue(jsonResponse(REVIEW_JSON))
        assertEquals(
            5,
            (repository.updateReview(7, 5, "Excellent") as ApiResult.Success).data.rating,
        )
        listOf(403 to "You are not allowed to update this review", 404 to "Review not found").forEach {
            server.enqueue(errorResponse(it.first, it.second))
            val error = repository.updateReview(7, 4, null) as ApiResult.Error
            assertEquals(it.first, error.statusCode)
        }
    }

    @Test
    fun `delete handles no content forbidden and not found`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        assertEquals(Unit, (repository.deleteReview(7) as ApiResult.Success).data)

        listOf(403 to "You are not allowed to delete this review", 404 to "Review not found").forEach {
            server.enqueue(errorResponse(it.first, it.second))
            val error = repository.deleteReview(7) as ApiResult.Error
            assertEquals(it.first, error.statusCode)
        }
    }

    @Test
    fun `malformed review response is safe`() = runTest {
        server.enqueue(jsonResponse("""{"id":"bad"}"""))
        val error = repository.getProductReviews(5) as ApiResult.Error
        assertEquals("Something went wrong. Please try again.", error.message)
    }

    private fun jsonResponse(body: String) = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    private fun errorResponse(status: Int, message: String) = MockResponse()
        .setResponseCode(status)
        .setHeader("Content-Type", "application/json")
        .setBody(
            """{"message":"$message","status":$status,"timestamp":"2026-07-30T13:30:00"}""",
        )

    private companion object {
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
