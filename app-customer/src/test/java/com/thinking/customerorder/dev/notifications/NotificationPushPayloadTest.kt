package com.thinking.customerorder.dev.notifications

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.local.NotificationDeviceStorage
import com.thinking.orderapplication.data.local.TokenStorage
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.notification.NotificationRepository
import com.thinking.orderapplication.domain.notification.NotificationType
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class NotificationPushPayloadTest {
    @Test
    fun `rider lifecycle event maps without trusting delivery state from push`() {
        val payload = NotificationPushPayload.parse(mapOf(
            "notificationId" to "123e4567-e89b-12d3-a456-426614174001",
            "eventType" to "CUSTOMER_ORDER_OUT_FOR_DELIVERY",
            "orderId" to "42", "orderChannel" to "MARKET",
            "title" to "Out for delivery", "body" to "Your order is on the way.",
            "deliveryStatus" to "DELIVERED",
        ))

        assertEquals(NotificationType.CUSTOMER_ORDER_OUT_FOR_DELIVERY, payload?.type)
        assertEquals(42L, payload?.orderId)
    }

    @Test fun `safe payload maps and ignores provider metadata`() {
        val payload = NotificationPushPayload.parse(mapOf(
            "notificationId" to UUID.randomUUID().toString(), "eventType" to "CUSTOMER_COD_COLLECTED",
            "orderId" to "41", "orderChannel" to "FOOD", "title" to "Paid on delivery",
            "body" to "Cash was collected.", "providerPaymentId" to "must-not-display",
        ))!!

        assertEquals(41L, payload.orderId)
        assertEquals(OrderChannel.FOOD, payload.orderChannel)
        assertFalse(payload.toString().contains("must-not-display"))
    }

    @Test fun `invalid or incomplete payload cannot create an order deep link`() {
        assertNull(NotificationPushPayload.parse(mapOf("orderId" to "41")))
        assertNull(NotificationDeepLinkParser.parse("foodnest://orders/FOOD/-1"))
        assertNull(NotificationDeepLinkParser.parse("https://attacker.example/orders/FOOD/41"))
        assertEquals(OrderChannel.MARKET to 41L, NotificationDeepLinkParser.parse("foodnest://orders/MARKET/41"))
    }

    @Test fun `token registers only for authenticated session and persists opaque device id`() = runTest {
        val tokens: TokenStorage = mockk()
        val devices: NotificationDeviceStorage = mockk(relaxed = true)
        val repository: NotificationRepository = mockk()
        coEvery { tokens.currentToken() } returns "jwt"
        coEvery { devices.installationId() } returns "installation-id"
        coEvery { devices.reassignmentAllowed() } returns false
        coEvery { repository.registerDevice("fcm-token", "installation-id", false) } returns ApiResult.Success("device-id")

        assertTrue(NotificationTokenRegistrar(tokens, devices, repository).registerIfAuthenticated("fcm-token"))
        coVerify { devices.saveDeviceId("device-id") }
        coVerify { devices.clearReassignmentPermission() }

        coEvery { tokens.currentToken() } returns null
        assertFalse(NotificationTokenRegistrar(tokens, devices, repository).registerIfAuthenticated("other-token"))
        coVerify(exactly = 0) { repository.registerDevice("other-token", any(), any()) }
    }
}
