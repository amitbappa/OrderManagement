package com.thinking.orderapplication.data.local

import com.thinking.orderapplication.domain.channel.ActiveOrderChannel
import com.thinking.orderapplication.domain.auth.clearAccountState
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import io.mockk.verify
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
        val cleaner: AccountScopedStateCleaner = mockk(relaxed = true)
        val registry = AccountScopedStateRegistry().apply { register(cleaner) }

        AccountLocalStateResetImpl(token, payment, channel, notifications, registry).clearAccountState()

        coVerify(exactly = 1) { token.clearToken() }
        coVerify(exactly = 1) { payment.clear() }
        coVerify(exactly = 1) { channel.clear() }
        coVerify(exactly = 1) { notifications.clearDeviceId() }
        coVerify(exactly = 1) { notifications.clearReassignmentPermission() }
        verify(exactly = 1) { cleaner.clearForAccountSwitch() }
    }

    @Test
    fun `logout handoff preserves installation but clears every user scoped state`() = runTest {
        val token: TokenStorage = mockk(relaxed = true)
        val payment: PaymentSessionStore = mockk(relaxed = true)
        val channel: ActiveOrderChannel = mockk(relaxed = true)
        val notifications: NotificationDeviceStorage = mockk(relaxed = true)
        val cleaner: AccountScopedStateCleaner = mockk(relaxed = true)
        val registry = AccountScopedStateRegistry().apply { register(cleaner) }

        AccountLocalStateResetImpl(token, payment, channel, notifications, registry)
            .clearAccountState(preserveNotificationHandoff = true)

        verify(exactly = 1) { cleaner.clearForAccountSwitch() }
        coVerify(exactly = 1) { payment.clear() }
        coVerify(exactly = 1) { token.clearToken() }
        coVerify(exactly = 0) { notifications.clearDeviceId() }
        coVerify(exactly = 0) { notifications.clearReassignmentPermission() }
    }
}
