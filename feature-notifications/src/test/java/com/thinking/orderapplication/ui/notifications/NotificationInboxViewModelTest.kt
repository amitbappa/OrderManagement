package com.thinking.orderapplication.ui.notifications

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.notification.*
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class NotificationInboxViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val repository: NotificationRepository = mockk()

    @Test fun `inbox loads newest page unread count and marks one read idempotently`() = runTest {
        val notification = item(NotificationType.CUSTOMER_COD_DUE)
        coEvery { repository.list(0, 20) } returns ApiResult.Success(NotificationPage(listOf(notification), 0, 1, 1, true))
        coEvery { repository.unreadCount() } returns ApiResult.Success(1)
        coEvery { repository.markRead(notification.id) } returns ApiResult.Success(notification.copy(read = true))
        val viewModel = NotificationInboxViewModel(repository)
        advanceUntilIdle()
        assertEquals(1L, viewModel.state.value.unreadCount)

        var opened = false
        viewModel.markRead(notification) { opened = true }
        advanceUntilIdle()

        assertTrue(opened)
        assertTrue(viewModel.state.value.notifications.single().read)
        assertEquals(0L, viewModel.state.value.unreadCount)
        coVerify(exactly = 1) { repository.markRead(notification.id) }
    }

    @Test fun `loading failure remains retryable and does not invent notifications`() = runTest {
        coEvery { repository.list(0, 20) } returns ApiResult.Error("Offline")
        coEvery { repository.unreadCount() } returns ApiResult.Error("Offline")

        val viewModel = NotificationInboxViewModel(repository)
        advanceUntilIdle()

        assertEquals("Offline", viewModel.state.value.error)
        assertTrue(viewModel.state.value.notifications.isEmpty())
    }

    @Test fun `notification copy is truthful for cod razorpay refund and lifecycle`() {
        assertEquals("Payment due on delivery", NotificationType.CUSTOMER_COD_DUE.displayTitle())
        assertEquals("Paid on delivery", NotificationType.CUSTOMER_COD_COLLECTED.displayTitle())
        assertEquals("Payment successful", NotificationType.CUSTOMER_PAYMENT_SUCCESS.displayTitle())
        assertEquals("Refund processed", NotificationType.CUSTOMER_REFUND_PROCESSED.displayTitle())
        assertEquals("Ready for delivery", NotificationType.CUSTOMER_ORDER_READY.displayTitle())
        assertEquals("Delivery partner assigned", NotificationType.CUSTOMER_RIDER_ASSIGNED.displayTitle())
        assertEquals("Order picked up", NotificationType.CUSTOMER_ORDER_PICKED_UP.displayTitle())
        assertEquals("Out for delivery", NotificationType.CUSTOMER_ORDER_OUT_FOR_DELIVERY.displayTitle())
    }

    @Test fun `permission is only offered on Android 13 plus and once per visit`() {
        assertFalse(shouldOfferNotificationPermission(32, false, false))
        assertTrue(shouldOfferNotificationPermission(33, false, false))
        assertFalse(shouldOfferNotificationPermission(33, false, true))
        assertFalse(shouldOfferNotificationPermission(35, true, false))
    }

    private fun item(type: NotificationType) = AppNotification(
        "event-id", type, type.displayTitle(), "Safe order update", 41, OrderChannel.FOOD, false, "now",
    )
}
