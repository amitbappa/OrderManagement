package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.api.SupportApi
import com.thinking.orderapplication.domain.auth.SessionGeneration
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.SupportRefundStatus
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SupportRefundMappingTest {
    @Test fun `refund wire status maps independently from resolved case and order lifecycle`() = runTest {
        MockWebServer().use { server ->
            val gson = Gson()
            val observed = mutableListOf<SessionGeneration?>()
            val client = OkHttpClient.Builder().addInterceptor { chain ->
                observed += chain.request().tag(SessionGeneration::class.java)
                chain.proceed(chain.request())
            }.build()
            val api = Retrofit.Builder().baseUrl(server.url("/")).client(client)
                .addConverterFactory(GsonConverterFactory.create(gson)).build().create(SupportApi::class.java)
            val repository = SupportRepositoryImpl(api, gson)
            val generation = SessionGeneration("refund-fixture")
            for ((wire, expected) in listOf(
                "COMPLETED" to SupportRefundStatus.UNKNOWN,
                "SUCCEEDED" to SupportRefundStatus.SUCCEEDED,
                "PROCESSING" to SupportRefundStatus.PROCESSING,
            )) {
                server.enqueue(MockResponse().setBody("""
                    {"id":5,"caseNumber":"CASE-5","orderId":42,"issueType":"OTHER","status":"RESOLVED",
                    "customerDescription":"Synthetic","currency":"INR","history":[],"refunds":[
                    {"id":7,"refundNumber":"REF-7","status":"$wire","totalAmount":10,"currency":"INR"}]}
                """.trimIndent()))
                val issue = withContext(generation) { repository.get(5) } as ApiResult.Success
                assertEquals(expected, issue.data.refunds.single().status)
                assertEquals("/api/issues/5", server.takeRequest().path)
            }
            assertEquals(List(3) { generation }, observed)
        }
    }
}
