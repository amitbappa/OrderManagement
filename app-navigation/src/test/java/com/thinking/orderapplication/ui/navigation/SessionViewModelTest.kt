package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.local.HomeSession
import com.thinking.orderapplication.data.local.TokenManager
import com.thinking.orderapplication.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    @get:Rule val dispatcherRule = MainDispatcherRule()

    private val token = MutableStateFlow<String?>(null)
    private val home = MutableStateFlow(HomeSession(null, null))
    private val storage = mockk<TokenManager> {
        every { token } returns this@SessionViewModelTest.token
        every { homeSession } returns home
    }

    @Test fun `token presence selects authenticated and signed out fixed target destinations`() = runTest {
        val vm = SessionViewModel(storage, mockk(relaxed = true))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.sessionState.collect {} }

        token.value = "fixture-bearer"
        advanceUntilIdle()
        assertEquals(SessionState.SignedIn, vm.sessionState.value)
        assertEquals(AppRoute.STORES, vm.sessionState.value.rootDestination())

        token.value = null
        advanceUntilIdle()
        assertEquals(SessionState.SignedOut, vm.sessionState.value)
        assertEquals(AppRoute.LOGIN, vm.sessionState.value.rootDestination())
    }

    @Test fun `combined startup waits for session and emits its restored preview together`() = runTest {
        val vm = SessionViewModel(storage, mockk(relaxed = true))
        assertNull(vm.homeSession.value)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.homeSession.collect {} }

        val restored = HomeSession("customer-session", OrderChannel.MARKET)
        home.value = restored
        advanceUntilIdle()
        assertEquals(restored, vm.homeSession.value)
    }

    @Test fun `explicit logout followed by sign in restores a fresh without sharing the old preview`() = runTest {
        val auth = mockk<AuthRepository>()
        coEvery { auth.logout() } coAnswers { home.value = HomeSession(null, null) }
        home.value = HomeSession("first", OrderChannel.MARKET)
        val vm = SessionViewModel(storage, auth)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.homeSession.collect {} }

        vm.logout()
        advanceUntilIdle()
        coVerify(exactly = 1) { auth.logout() }
        assertEquals(HomeSession(null, null), vm.homeSession.value)

        home.value = HomeSession("second", null)
        advanceUntilIdle()
        assertEquals(HomeSession("second", null), vm.homeSession.value)
    }

    @Test fun `channel selection saves the displayed session generation with the preview`() = runTest {
        coEvery { storage.saveHomePreview("displayed-session", OrderChannel.FOOD, false) } returns Unit
        val vm = SessionViewModel(storage, mockk(relaxed = true))
        vm.saveHomePreview("displayed-session", OrderChannel.FOOD)
        advanceUntilIdle()
        coVerify(exactly = 1) { storage.saveHomePreview("displayed-session", OrderChannel.FOOD, false) }
    }
}
