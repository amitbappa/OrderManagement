package com.thinking.orderapplication.data.repository

import com.google.gson.Gson
import com.thinking.orderapplication.data.remote.ApiErrorParser
import com.thinking.orderapplication.data.remote.api.NotificationApi
import com.thinking.orderapplication.data.remote.dto.NotificationDeviceRequestDto
import com.thinking.orderapplication.data.remote.mapper.toDomain
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.notification.NotificationRepository
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

class NotificationRepositoryImpl @Inject constructor(
    private val api: NotificationApi,
    gson: Gson,
) : NotificationRepository {
    private val errors = ApiErrorParser(gson)

    override suspend fun list(page: Int, size: Int) = execute({ api.list(page, size) }, "Unable to load notifications.") { it.toDomain() }
    override suspend fun unreadCount() = execute(api::unreadCount, "Unable to load unread count.") { it.unreadCount }
    override suspend fun markRead(id: String) = execute({ api.markRead(id) }, "Unable to mark notification read.") { it.toDomain() }
    override suspend fun markAllRead() = execute(api::markAllRead, "Unable to mark notifications read.") { it.markedRead }
    override suspend fun registerDevice(
        token: String,
        installationId: String,
        allowReassignment: Boolean,
        reassignmentDeviceId: String?,
    ) = execute(
        {
            api.registerDevice(
                NotificationDeviceRequestDto(
                    token,
                    installationId,
                    allowInstallationReassignment = allowReassignment,
                    reassignmentDeviceId = reassignmentDeviceId,
                ),
            )
        },
        "Unable to enable push notifications.",
    ) { it.id }

    override suspend fun deactivateDevice(deviceId: String): ApiResult<Unit> = try {
        val response = api.deactivateDevice(deviceId)
        if (response.isSuccessful) ApiResult.Success(Unit)
        else errors.error(response, "Unable to deactivate push notifications.")
    } catch (_: IOException) {
        ApiResult.Error("Unable to reach the server. Check your connection and try again.")
    } catch (_: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }

    private suspend fun <Dto : Any, Domain> execute(
        request: suspend () -> Response<Dto>,
        fallback: String,
        transform: (Dto) -> Domain,
    ): ApiResult<Domain> = try {
        val response = request()
        val body = response.body()
        if (response.isSuccessful && body != null) ApiResult.Success(transform(body))
        else if (response.isSuccessful) ApiResult.Error("The server returned an empty response.", response.code())
        else errors.error(response, fallback)
    } catch (_: IOException) {
        ApiResult.Error("Unable to reach the server. Check your connection and try again.")
    } catch (_: Exception) {
        ApiResult.Error("Something went wrong. Please try again.")
    }
}
