package com.thinking.orderapplication.data.local

import com.thinking.orderapplication.domain.channel.ActiveOrderChannel
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class AccountLocalStateResetImplTest {
    @Test
    fun `irreversible account reset clears token payment session and active channel`() = runTest {
        val token: TokenStorage = mockk(relaxed = true)
        val payment: PaymentSessionStore = mockk(relaxed = true)
        val channel: ActiveOrderChannel = mockk(relaxed = true)
        val notifications: NotificationDeviceStorage = mockk(relaxed = true)

        AccountLocalStateResetImpl(token, payment, channel, notifications).clearAccountState()

        coVerify(exactly = 1) { token.clearToken() }
        coVerify(exactly = 1) { payment.clear() }
        coVerify(exactly = 1) { channel.clear() }
        coVerify(exactly = 1) { notifications.clearDeviceId() }
        coVerify(exactly = 1) { notifications.clearReassignmentPermission() }
    }
}
