package com.thinking.orderapplication.data.remote.api

import com.thinking.orderapplication.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface NotificationApi {
    @GET("api/notifications")
    suspend fun list(@Query("page") page: Int, @Query("size") size: Int): Response<NotificationPageDto>

    @GET("api/notifications/unread-count")
    suspend fun unreadCount(): Response<NotificationUnreadCountDto>

    @PATCH("api/notifications/{id}/read")
    suspend fun markRead(@Path("id") id: String): Response<NotificationDto>

    @PATCH("api/notifications/read-all")
    suspend fun markAllRead(): Response<NotificationReadAllDto>

    @POST("api/notifications/devices")
    suspend fun registerDevice(@Body request: NotificationDeviceRequestDto): Response<NotificationDeviceResponseDto>

    @DELETE("api/notifications/devices/{id}")
    suspend fun deactivateDevice(@Path("id") id: String): Response<Unit>
}
