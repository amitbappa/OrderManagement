package com.thinking.orderapplication.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.MarketCheckoutScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PaymentSessionStoreTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun `the owned store checkout survives restart and releases only the matching payment`() = runTest {
        val auth = PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("auth.preferences_pb") }
        val payments = PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("payments.preferences_pb") }
        val tokens = TokenManager(auth)
        tokens.replaceSession("synthetic") {}
        val generation = checkNotNull(tokens.currentGeneration())
        val first = MarketCheckoutScope(4, 41)
        val second = MarketCheckoutScope(5, 51)
        val store = PaymentSessionStore(payments, tokens)
        assertTrue(store.beginMarketCheckout(generation, first))
        assertFalse(store.beginMarketCheckout(generation, second))
        val restored = PaymentSessionStore(payments, TokenManager(auth))
        assertEquals(first, restored.marketCheckout(generation))
        restored.bindMarketOrder(generation, first, 201)
        restored.save(generation, 10, 201, OrderChannel.MARKET)
        restored.clear(generation, 10, 201, OrderChannel.FOOD)
        assertEquals(first, restored.marketCheckout(generation))
        restored.clear(generation, 10, 201, OrderChannel.MARKET)
        assertNull(restored.marketCheckout(generation))
        assertTrue(restored.beginMarketCheckout(generation, second))
        tokens.replaceSession("replacement") { store.clear() }
        assertNull(store.marketCheckout(generation))
        assertNull(store.marketCheckout(checkNotNull(tokens.currentGeneration())))
    }

    @Test fun `a previous reference and timestamp acknowledgment still matches the verified reference`() = runTest {
        val tokens = TokenManager(PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("auth.preferences_pb") })
        val data = PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("payments.preferences_pb") }
        val store = PaymentSessionStore(data, tokens)
        tokens.replaceSession("synthetic-token") {}
        val generation = checkNotNull(tokens.currentGeneration())
        store.save(generation, 10, 30, OrderChannel.MARKET)
        store.acknowledgeFailure(generation, 10, 30, OrderChannel.MARKET, "PAY-TEST|2026-12-17T08:45:00")
        assertEquals("PAY-TEST", store.current(generation)?.acknowledgedFailure)
        store.save(generation, 10, 30, OrderChannel.MARKET, verifiedFailure = "PAY-TEST")
        assertEquals("PAY-TEST", store.current(generation)?.acknowledgedFailure)
    }

    @Test fun `failed acknowledgment survives restart and is scoped to the exact attempt and sign-in`() = runTest {
        val auth = PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("auth.preferences_pb") }
        val data = PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("payments.preferences_pb") }
        val tokens = TokenManager(auth)
        tokens.replaceSession("synthetic-token") {}
        val generation = checkNotNull(tokens.currentGeneration())
        val store = PaymentSessionStore(data, tokens)
        store.save(generation, 10, 30, OrderChannel.MARKET)
        store.acknowledgeFailure(generation, 10, 30, OrderChannel.FOOD, "incorrect")
        store.acknowledgeFailure(generation, 11, 30, OrderChannel.MARKET, "incorrect")
        assertNull(store.current(generation)?.acknowledgedFailure)
        store.acknowledgeFailure(generation, 10, 30, OrderChannel.MARKET, "verified-failure")
        val restartedTokens = TokenManager(auth)
        val restarted = PaymentSessionStore(data, restartedTokens)
        assertEquals("verified-failure", restarted.current(generation)?.acknowledgedFailure)
        restarted.save(generation, 10, 30, OrderChannel.MARKET, verifiedFailure = "verified-failure")
        assertEquals("verified-failure", restarted.current(generation)?.acknowledgedFailure)
        restarted.save(generation, 10, 30, OrderChannel.MARKET, verifiedFailure = "new-outcome")
        assertNull(restarted.current(generation)?.acknowledgedFailure)
        restartedTokens.replaceSession("synthetic-token") {}
        val newGeneration = checkNotNull(restartedTokens.currentGeneration())
        restarted.save(newGeneration, 10, 30, OrderChannel.MARKET)
        restarted.acknowledgeFailure(generation, 10, 30, OrderChannel.MARKET, "old-generation")
        assertNull(restarted.current(newGeneration)?.acknowledgedFailure)
    }

    @Test fun `same saved session can recover and retain provider identity after restart`() = runTest {
        val tokensFile = folder.root.resolve("auth.preferences_pb")
        val paymentsFile = folder.root.resolve("payments.preferences_pb")
        val authData = PreferenceDataStoreFactory.create(scope = backgroundScope) { tokensFile }
        val tokens = TokenManager(authData)
        val data = PreferenceDataStoreFactory.create(scope = backgroundScope) { paymentsFile }
        tokens.replaceSession("synthetic-token") {}
        val generation = checkNotNull(tokens.currentGeneration())
        val store = PaymentSessionStore(data, tokens)
        store.save(generation, 10, 30, OrderChannel.MARKET, "synthetic-provider")
        val restartedTokens = TokenManager(authData)
        assertEquals(generation, restartedTokens.currentGeneration())
        val restartedStore = PaymentSessionStore(data, restartedTokens)
        restartedStore.save(generation, 10, 30, OrderChannel.MARKET)
        assertEquals(PendingPaymentIds(10, 30, OrderChannel.MARKET, "synthetic-provider"), restartedStore.current(generation))
    }

    @Test fun `replacement and logout reject delayed writes reads and queued navigation`() = runTest {
        val tokens = TokenManager(PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("auth.preferences_pb") })
        val data = PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("payments.preferences_pb") }
        val store = PaymentSessionStore(data, tokens)
        tokens.replaceSession("same-synthetic-token") {}
        val first = checkNotNull(tokens.currentGeneration())
        store.save(first, 10, 30, OrderChannel.FOOD)
        val queued = SessionPendingPayment(first, checkNotNull(store.current(first)))

        val clearing = CompletableDeferred<Unit>()
        val released = CompletableDeferred<Unit>()
        val replace = launch {
            tokens.replaceSession("same-synthetic-token") {
                clearing.complete(Unit)
                released.await()
                store.clear()
            }
        }
        clearing.await()
        val lateWrite = launch {
            store.save(first, 11, 31, OrderChannel.FOOD)
            store.navigateIfCurrent(queued) { error("Stale recovery navigation") }
        }
        released.complete(Unit)
        replace.join()
        lateWrite.join()

        val current = checkNotNull(tokens.currentGeneration())
        assertNull(store.current(first))
        assertNull(store.current(current))
        store.save(current, 12, 32, OrderChannel.MARKET)
        store.clear(current, 10, 30, OrderChannel.FOOD)
        assertNotNull(store.current(current))
        tokens.clearSession { store.clear() }
        store.save(current, 12, 32, OrderChannel.MARKET)
        assertNull(store.current(current))
        assertEquals(true, data.data.first().asMap().isEmpty())
    }

    @Test fun `verification cannot replace a newer payment saved during the request`() = runTest {
        val tokens = TokenManager(PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("auth.preferences_pb") })
        val data = PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("payments.preferences_pb") }
        val store = PaymentSessionStore(data, tokens)
        tokens.replaceSession("synthetic-token") {}
        val generation = checkNotNull(tokens.currentGeneration())
        data.edit {
            it[longPreferencesKey("payment_id")] = 10
            it[longPreferencesKey("order_id")] = 30
        }
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val migration = launch {
            store.migrateLegacy(generation) {
                started.complete(Unit)
                release.await()
                LegacyPaymentVerification.Verified(OrderChannel.FOOD)
            }
        }
        started.await()
        store.save(generation, 11, 31, OrderChannel.MARKET)
        release.complete(Unit)
        migration.join()

        assertEquals(PendingPaymentIds(11, 31, OrderChannel.MARKET, null), store.current(generation))
    }

    @Test fun `legacy payment stays private until verified and retains its provider handoff`() = runTest {
        val tokens = TokenManager(PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("auth.preferences_pb") })
        val data = PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("payments.preferences_pb") }
        val store = PaymentSessionStore(data, tokens)
        tokens.replaceSession("synthetic-token") {}
        val generation = checkNotNull(tokens.currentGeneration())
        data.edit {
            it[longPreferencesKey("payment_id")] = 10
            it[longPreferencesKey("order_id")] = 30
            it[stringPreferencesKey("provider_order_id")] = "fixture-provider"
        }
        val expected = PendingPaymentIds(10, 30, null, "fixture-provider")
        assertNull(store.current(generation))
        val retry = store.migrateLegacy(generation) { candidate ->
            assertEquals(expected, candidate)
            LegacyPaymentVerification.Retry
        }
        assertEquals(true, retry)
        assertNull(store.current(generation))
        store.migrateLegacy(generation) { candidate ->
            assertEquals(expected, candidate)
            LegacyPaymentVerification.Verified(OrderChannel.FOOD)
        }
        val saved = expected.copy(channel = OrderChannel.FOOD)
        assertEquals(saved, store.current(generation))
        var navigations = 0
        store.navigateIfCurrent(SessionPendingPayment(generation, saved)) { navigations++ }
        assertEquals(1, navigations)
    }
}
