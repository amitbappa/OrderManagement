package com.thinking.orderapplication.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.AccountScopedStateCleaner
import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.clearAccountState
import com.thinking.orderapplication.domain.channel.ActiveOrderChannel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AccountLocalStateResetImplTest {
    @get:Rule val folder = TemporaryFolder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val payment: PaymentSessionStore = mockk(relaxed = true)
    private val channel: ActiveOrderChannel = mockk(relaxed = true)
    private val notifications: NotificationDeviceStorage = mockk(relaxed = true)
    private val cleaner: AccountScopedStateCleaner = mockk(relaxed = true)
    private lateinit var tokens: TokenManager
    private lateinit var account: AccountLocalStateResetImpl
    private lateinit var initialId: String

    @Before fun setUp() = runBlocking {
        tokens = TokenManager(PreferenceDataStoreFactory.create(scope = scope) { folder.root.resolve("auth.preferences_pb") })
        val registry = AccountScopedStateRegistry().apply { register(cleaner) }
        account = AccountLocalStateResetImpl(tokens, payment, channel, notifications, registry)
        account.signIn("first")
        initialId = checkNotNull(tokens.homeSession.first().id)
        tokens.saveHomePreview(initialId, OrderChannel.MARKET)
    }

    @After fun tearDown() { scope.cancel() }

    @Test fun `account reset clears token preview payment session and active channel`() = runBlocking {
        account.clearAccountState()

        assertNull(tokens.currentToken())
        assertNull(tokens.homeSession.first().previewChannel)
        coVerify(exactly = 1) { payment.clearForAccountSwitch() }
        coVerify(exactly = 1) { channel.clear() }
        coVerify(exactly = 1) { notifications.clearDeviceId() }
        coVerify(exactly = 1) { notifications.clearReassignmentPermission() }
        verify(exactly = 1) { cleaner.clearForAccountSwitch() }
    }

    @Test fun `explicit logout and subsequent sign-in keep device handoff and start a clean session`() = runBlocking {
        account.finishLogout(checkNotNull(account.beginLogout()))
        assertNull(tokens.currentToken())
        assertNull(tokens.homeSession.first().previewChannel)

        account.signIn("second")
        assertEquals("second", tokens.currentToken())
        assertNotEquals(initialId, tokens.homeSession.first().id)
        assertNull(tokens.homeSession.first().previewChannel)
        verify(exactly = 1) { cleaner.clearForAccountSwitch() }
        coVerify(exactly = 1) { payment.clearForAccountSwitch() }
        coVerify(exactly = 1) { channel.clear() }
        coVerify(exactly = 1) { notifications.allowReassignment() }
        coVerify(exactly = 0) { notifications.clearDeviceId() }
        coVerify(exactly = 0) { notifications.clearReassignmentPermission() }
    }

    @Test fun `publishing a Cart response waits for explicit logout teardown and rejects its old generation`() = runBlocking {
        val generation = checkNotNull(tokens.currentGeneration())
        val resetStarted = CompletableDeferred<Unit>()
        val completeReset = CompletableDeferred<Unit>()
        coEvery { payment.clearForAccountSwitch() } coAnswers {
            resetStarted.complete(Unit)
            completeReset.await()
        }
        val logout = async { account.finishLogout(checkNotNull(account.beginLogout())) }
        resetStarted.await()
        var published = false
        val pending = async(start = CoroutineStart.UNDISPATCHED) {
            tokens.publishIfCurrent(generation) { published = true }
        }
        try {
            assertFalse(pending.isCompleted)
        } finally {
            completeReset.complete(Unit)
        }
        logout.await()
        assertFalse(pending.await())
        assertFalse(published)
        assertNull(tokens.currentGeneration())

        account.signIn("second")
        assertTrue(tokens.publishIfCurrent(checkNotNull(tokens.currentGeneration())) { published = true })
        assertTrue(published)
    }

    @Test fun `account replacement clears old scoped state and late logout cannot clear the new session`() = runBlocking {
        val logout = checkNotNull(account.beginLogout())
        account.signIn("second")
        val replacement = tokens.homeSession.first()
        assertNotEquals(initialId, replacement.id)
        assertNull(replacement.previewChannel)
        tokens.saveHomePreview(checkNotNull(replacement.id), OrderChannel.FOOD)
        tokens.saveHomePreview(initialId, OrderChannel.MARKET)
        account.finishLogout(logout)

        assertEquals("second", tokens.currentToken())
        assertEquals(OrderChannel.FOOD, tokens.homeSession.first().previewChannel)
        verify(exactly = 1) { cleaner.clearForAccountSwitch() }
        coVerify(exactly = 1) { channel.clear() }
        coVerify(exactly = 1) { notifications.clearReassignmentPermission() }
    }
}
